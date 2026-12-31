package tn.esprit.speakup.analysis.moteur;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.k2fsa.sherpa.onnx.OnlineModelConfig;
import com.k2fsa.sherpa.onnx.OnlineRecognizer;
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OnlineRecognizerResult;
import com.k2fsa.sherpa.onnx.OnlineStream;
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig;

/**
 * Reconnaissance vocale : transforme un fichier audio (WAV mono 16 bits) en texte.
 * Moteur sherpa-onnx (reseau de neurones), un modele par langue. Tout se passe dans ce service :
 * la voix de l'apprenant n'est envoyee a aucun site exterieur.
 */
@Component
public class MoteurVocal {

    private static final Logger log = LoggerFactory.getLogger(MoteurVocal.class);
    public static final String NOM = "sherpa-onnx (zipformer)";

    private final Path dossierModeles;
    private final Path dossierAudio;
    // un modele par langue, charge une seule fois puis garde en memoire
    private final Map<String, OnlineRecognizer> moteurs = new HashMap<>();

    public MoteurVocal(@Value("${moteur.modeles}") String dossierModeles,
                       @Value("${audio.dossier}") String dossierAudio) {
        this.dossierModeles = Path.of(dossierModeles);
        this.dossierAudio = Path.of(dossierAudio);
    }

    /** Ecoute un enregistrement. Vide si le fichier audio ou le moteur n'est pas disponible. */
    public synchronized Optional<Ecoute> ecouter(String cheminStockage, String langue) {
        // on garde seulement le nom du fichier : impossible de lire un autre dossier du serveur
        String nom = new File(cheminStockage == null ? "" : cheminStockage).getName();
        Path fichier = dossierAudio.resolve(nom);
        if (nom.isBlank() || !Files.isRegularFile(fichier)) {
            log.warn("Fichier audio introuvable : {}", fichier);
            return Optional.empty();
        }
        if (!preparer(langue)) return Optional.empty();
        try {
            return Optional.of(transcrire(fichier, moteurs.get(langue)));
        } catch (IOException | UnsupportedAudioFileException | RuntimeException e) {
            log.error("Reconnaissance vocale impossible pour {} : {}", fichier, e.toString());
            return Optional.empty();
        }
    }

    /** Charge le modele d'une langue. Faux si le modele ou la bibliotheque native n'est pas installe. */
    public synchronized boolean preparer(String langue) {
        Path modele = dossierModeles.resolve(langue.toLowerCase());
        if (!Files.isDirectory(modele)) {
            log.warn("Modele vocal introuvable : {} (il est installe par le Dockerfile)", modele);
            return false;
        }
        try {
            moteurs.computeIfAbsent(langue, l -> charger(modele));
            return true;
        } catch (RuntimeException | LinkageError e) {
            log.error("Modele vocal {} non charge : {}", modele, e.toString());
            return false;
        }
    }

    private Ecoute transcrire(Path fichier, OnlineRecognizer moteur)
            throws IOException, UnsupportedAudioFileException {
        try (AudioInputStream wav = AudioSystem.getAudioInputStream(fichier.toFile())) {
            AudioFormat format = wav.getFormat();
            if (format.getChannels() != 1 || format.getSampleSizeInBits() != 16 || format.isBigEndian()) {
                throw new UnsupportedAudioFileException("un fichier WAV mono 16 bits est attendu");
            }
            int frequence = (int) format.getSampleRate();
            float[] son = versNombres(wav.readAllBytes());

            OnlineStream flux = moteur.createStream();
            try {
                flux.acceptWaveform(son, frequence);
                flux.acceptWaveform(new float[frequence], frequence); // 1 s de silence : ne pas couper le dernier mot
                flux.inputFinished();
                while (moteur.isReady(flux)) moteur.decode(flux);
                OnlineRecognizerResult r = moteur.getResult(flux);
                return new Ecoute(r.getText().trim().replace('’', '\''),
                        versMots(r.getTokens(), r.getTimestamps(), r.getYsProbs()), son, frequence);
            } finally {
                flux.release(); // memoire native : le ramasse-miettes de Java ne la libere pas tout seul
            }
        }
    }

    private OnlineRecognizer charger(Path modele) {
        log.info("Chargement du modele vocal {}", modele);
        OnlineTransducerModelConfig reseau = OnlineTransducerModelConfig.builder()
                .setEncoder(modele.resolve("encoder.onnx").toString())
                .setDecoder(modele.resolve("decoder.onnx").toString())
                .setJoiner(modele.resolve("joiner.onnx").toString())
                .build();
        return new OnlineRecognizer(OnlineRecognizerConfig.builder()
                .setOnlineModelConfig(OnlineModelConfig.builder()
                        .setTransducer(reseau)
                        .setTokens(modele.resolve("tokens.txt").toString())
                        .setNumThreads(2)
                        .build())
                .setDecodingMethod("greedy_search")
                .build());
    }

    /** Le WAV contient des entiers sur 2 octets, le moteur attend des nombres entre -1 et 1. */
    private static float[] versNombres(byte[] octets) {
        float[] son = new float[octets.length / 2];
        for (int i = 0; i < son.length; i++) {
            son[i] = (short) ((octets[2 * i] & 0xff) | (octets[2 * i + 1] << 8)) / 32768f;
        }
        return son;
    }

    /**
     * Le moteur rend des morceaux de mots (" B", "on", "j", "our") : un morceau qui commence
     * par un espace ouvre un nouveau mot. Confiance du mot = moyenne de ses morceaux.
     */
    static List<Mot> versMots(String[] morceaux, float[] temps, float[] logProbas) {
        List<Mot> mots = new ArrayList<>();
        StringBuilder texte = new StringBuilder();
        double debut = 0, fin = 0, somme = 0;
        int n = 0;
        for (int i = 0; i < morceaux.length; i++) {
            if (morceaux[i].startsWith(" ") && n > 0) {
                ajouter(mots, texte, debut, fin, somme / n);
                texte.setLength(0);
                somme = 0;
                n = 0;
            }
            if (n == 0) debut = temps[i];
            fin = temps[i];
            texte.append(morceaux[i]);
            somme += Math.exp(logProbas[i]);
            n++;
        }
        if (n > 0) ajouter(mots, texte, debut, fin, somme / n);
        return mots;
    }

    private static void ajouter(List<Mot> mots, StringBuilder texte, double debut, double fin, double confiance) {
        // enlever la ponctuation autour du mot
        String mot = texte.toString().replace('’', '\'').replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}']+$", "");
        if (!mot.isEmpty()) mots.add(new Mot(mot, debut, fin, confiance));
    }
}
