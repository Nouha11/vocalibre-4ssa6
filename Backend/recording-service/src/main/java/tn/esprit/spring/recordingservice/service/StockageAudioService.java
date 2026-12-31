package tn.esprit.spring.recordingservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

// Garde les fichiers audio dans un dossier (volume Docker "audio_data").
// analysis-service lit le meme dossier : l'evenement audio.received transporte
// seulement le chemin du fichier, car un message RabbitMQ doit rester petit.
@Service
@Slf4j
public class StockageAudioService {

    private final Path dossier;

    public StockageAudioService(@Value("${audio.dossier}") String dossier) {
        this.dossier = Path.of(dossier);
    }

    // Enregistrer un fichier WAV. Le nom est cree par le serveur : deux fichiers ne se remplacent jamais.
    public String enregistrer(MultipartFile fichier) {
        try {
            byte[] contenu = fichier.getBytes();
            if (!estWav(contenu)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un fichier audio WAV est attendu");
            }
            Files.createDirectories(dossier);
            Path cible = dossier.resolve(UUID.randomUUID() + ".wav");
            Files.write(cible, contenu);
            return "/audio/" + cible.getFileName();
        } catch (IOException e) {
            log.error("Fichier audio non enregistre", e);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Le fichier audio n'a pas pu etre enregistre", e);
        }
    }

    // Lire le fichier audio d'un enregistrement (404 s'il n'existe pas, ex. enregistrement cree dans Postman)
    public Resource lire(String cheminStockage) {
        Path fichier = trouver(cheminStockage);
        if (!Files.isRegularFile(fichier)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun fichier audio pour cet enregistrement");
        }
        return new FileSystemResource(fichier);
    }

    public boolean existe(String cheminStockage) {
        return Files.isRegularFile(trouver(cheminStockage));
    }

    // On garde seulement le nom du fichier : impossible de sortir du dossier audio
    private Path trouver(String cheminStockage) {
        return dossier.resolve(new File(cheminStockage).getName());
    }

    // Supprimer le fichier audio d'un enregistrement (rien a faire s'il n'existe pas)
    public void supprimer(String cheminStockage) {
        try {
            Files.deleteIfExists(trouver(cheminStockage));
        } catch (IOException e) {
            log.error("Fichier audio {} non supprime : {}", cheminStockage, e.getMessage());
        }
    }

    // Un fichier WAV commence par "RIFF", puis "WAVE" a partir du 9e octet
    private boolean estWav(byte[] contenu) {
        return contenu.length > 44
                && "RIFF".equals(new String(contenu, 0, 4, StandardCharsets.US_ASCII))
                && "WAVE".equals(new String(contenu, 8, 4, StandardCharsets.US_ASCII));
    }
}
