package tn.esprit.speakup.analysis.moteur;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Charge les modeles FR et EN des le demarrage, en arriere-plan :
 * sinon le premier apprenant attendrait leur chargement (10 a 20 secondes).
 */
@Component
@RequiredArgsConstructor
public class Prechauffage {

    private final MoteurVocal moteurVocal;
    private final CorrecteurGrammaire correcteur;

    @EventListener(ApplicationReadyEvent.class)
    public void demarrer() {
        Thread chargement = new Thread(() -> {
            if (!moteurVocal.preparer("FR") || !moteurVocal.preparer("EN")) return; // hors de Docker : rien a charger
            correcteur.chercher("Bonjour.", "FR");
            correcteur.chercher("Hello.", "EN");
        }, "prechauffage");
        chargement.setDaemon(true); // ne bloque pas l'arret du service
        chargement.start();
    }
}
