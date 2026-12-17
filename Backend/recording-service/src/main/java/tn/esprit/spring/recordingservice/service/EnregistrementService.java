
package tn.esprit.spring.recordingservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.spring.recordingservice.client.ContentClient;
import tn.esprit.spring.recordingservice.client.SujetDTO;
import tn.esprit.spring.recordingservice.entity.Enregistrement;
import tn.esprit.spring.recordingservice.entity.EvenementOutbox;
import tn.esprit.spring.recordingservice.entity.enums.StatutEvenement;
import tn.esprit.spring.recordingservice.repository.EnregistrementRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EnregistrementService {

    private final EnregistrementRepository enregistrementRepository;
    private final ContentClient contentClient;
    private final EvenementOutboxService evenementOutboxService;
    private final ObjectMapper objectMapper;

    // Ajouter un enregistrement et créer son événement Outbox
    @Transactional
    public Enregistrement ajouter(Enregistrement enregistrement) {

        // 1. Communication synchrone avec Content Service
        SujetDTO sujet =
                contentClient.obtenirSujet(enregistrement.getSujetId());

        if (sujet == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Sujet introuvable"
            );
        }

        // 2. Enregistrer l'enregistrement audio
        Enregistrement enregistrementSauvegarde =
                enregistrementRepository.save(enregistrement);

        // 3. Construire le contenu de l'événement
        Map<String, Object> payload = Map.of(
                "eventType", "audio.received",
                "recordingId", enregistrementSauvegarde.getId(),
                "utilisateurId", enregistrementSauvegarde.getUtilisateurId(),
                "sujetId", enregistrementSauvegarde.getSujetId(),
                "nomFichier", enregistrementSauvegarde.getNomFichier(),
                "cheminStockage", enregistrementSauvegarde.getCheminStockage(),
                "dureeSecondes",
                enregistrementSauvegarde.getDureeSecondes() == null
                        ? 0 : enregistrementSauvegarde.getDureeSecondes(),
                "dateCreation",
                enregistrementSauvegarde.getDateCreation().toString()
        );

        try {
            String payloadJson = objectMapper.writeValueAsString(payload);

            // 4. Créer l'événement Outbox
            EvenementOutbox evenement = EvenementOutbox.builder()
                    .aggregateId(enregistrementSauvegarde.getId())
                    .typeEvenement("audio.received")
                    .payload(payloadJson)
                    .statut(StatutEvenement.PENDING)
                    .build();

            evenementOutboxService.ajouter(evenement);

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Erreur lors de la création du JSON de l'événement audio",
                    e
            );
        }

        return enregistrementSauvegarde;
    }

    public List<Enregistrement> recupererTous() {
        return enregistrementRepository.findAll();
    }

    public Optional<Enregistrement> recupererParId(Long id) {
        return enregistrementRepository.findById(id);
    }

    public List<Enregistrement> recupererParUtilisateur(Long utilisateurId) {
        return enregistrementRepository.findByUtilisateurId(utilisateurId);
    }

    public List<Enregistrement> recupererParUtilisateurEtSujet(
            Long utilisateurId, Long sujetId) {

        return enregistrementRepository
                .findByUtilisateurIdAndSujetIdOrderByDateCreationDesc(
                        utilisateurId, sujetId
                );
    }

    public void supprimer(Long id) {
        enregistrementRepository.deleteById(id);
    }
}
