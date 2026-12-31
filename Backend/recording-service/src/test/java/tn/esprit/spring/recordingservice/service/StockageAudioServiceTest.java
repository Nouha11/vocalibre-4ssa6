package tn.esprit.spring.recordingservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StockageAudioServiceTest {

    @TempDir Path dossier;

    private MockMultipartFile fichier(String debut) {
        byte[] contenu = new byte[100];
        System.arraycopy(debut.getBytes(), 0, contenu, 0, debut.length());
        return new MockMultipartFile("fichier", "voix.wav", "audio/wav", contenu);
    }

    @Test
    void wavEnregistrePuisSupprime() {
        StockageAudioService service = new StockageAudioService(dossier.toString());

        String chemin = service.enregistrer(fichier("RIFF0000WAVE"));
        Path cible = dossier.resolve(Path.of(chemin).getFileName().toString());
        assertTrue(chemin.startsWith("/audio/") && Files.exists(cible));

        service.supprimer(chemin);
        assertFalse(Files.exists(cible));
    }

    @Test
    void autreFichierRefuse400() {
        StockageAudioService service = new StockageAudioService(dossier.toString());
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.enregistrer(fichier("<html>"))).getStatusCode().value());
    }

    // "../" dans le chemin : on ne sort jamais du dossier audio
    @Test
    void suppressionLimiteeAuDossierAudio() throws Exception {
        Path secret = Files.writeString(dossier.resolve("secret.txt"), "x");
        new StockageAudioService(dossier.resolve("audio").toString()).supprimer("../secret.txt");
        assertTrue(Files.exists(secret));
    }
}
