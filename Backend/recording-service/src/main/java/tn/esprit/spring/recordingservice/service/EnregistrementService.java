
package tn.esprit.spring.recordingservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.spring.recordingservice.client.ContentClient;
import tn.esprit.spring.recordingservice.client.SujetDTO;
import tn.esprit.spring.recordingservice.entity.Enregistrement;
import tn.esprit.spring.recordingservice.entity.EvenementOutbox;
import tn.esprit.spring.recordingservice.entity.enums.StatutEnregistrement;
import tn.esprit.spring.recordingservice.entity.enums.StatutEvenement;
import tn.esprit.spring.recordingservice.repository.ConsentementAudioRepository;
import tn.esprit.spring.recordingservice.repository.EnregistrementRepository;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EnregistrementService {

    private final EnregistrementRepository enregistrementRepository;
    private final ConsentementAudioRepository consentementRepository;
    private final ContentClient contentClient;
    private final EvenementOutboxService evenementOutboxService;
    private final ObjectMapper objectMapper;
    private final StockageAudioService stockageAudio;
    private final AccesAudio accesAudio;

    // Ajouter un enregistrement et créer son événement Outbox
    @Transactional
    public Enregistrement ajouter(Enregistrement enregistrement) {

        if (enregistrement.getUtilisateurId() == null || enregistrement.getSujetId() == null
                || enregistrement.getNomFichier() == null || enregistrement.getCheminStockage() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "utilisateurId, sujetId, nomFichier et cheminStockage sont obligatoires"
            );
        }

        // Un fichier audio deja utilise par un autre apprenant ne peut pas etre repris : la voix est personnelle
        String fichier = new File(enregistrement.getCheminStockage()).getName();
        if (stockageAudio.existe(fichier) && enregistrementRepository
                .existsByCheminStockageEndingWithAndUtilisateurIdNot(fichier, enregistrement.getUtilisateurId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ce fichier audio appartient a un autre apprenant");
        }

        // 1. Communication synchrone avec Content Service
        SujetDTO sujet =
                contentClient.obtenirSujet(enregistrement.getSujetId());

        if (sujet == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Sujet introuvable"
            );
        }

        // 2. Enregistrer l'enregistrement audio, avec la langue du sujet
        enregistrement.setLangue(sujet.getLangue());
        Enregistrement enregistrementSauvegarde =
                enregistrementRepository.save(enregistrement);

        // 3. Construire le contenu de l'événement
        Map<String, Object> payload = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "enregistrementId", enregistrementSauvegarde.getId(),
                "apprenantId", String.valueOf(enregistrementSauvegarde.getUtilisateurId()),
                "sujetId", enregistrementSauvegarde.getSujetId(),
                "langue", sujet.getLangue(),
                "niveau", sujet.getNiveau(),
                "cheminStockage", enregistrementSauvegarde.getCheminStockage(),
                "dureeSecondes",
                enregistrementSauvegarde.getDureeSecondes() == null
                        ? 0 : enregistrementSauvegarde.getDureeSecondes()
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

    // analysis.completed : l'analyse est terminee, l'enregistrement peut etre corrige.
    // Un message recu deux fois ne change rien : le statut reste ANALYZED.
    @Transactional
    public void marquerAnalyse(Long id) {
        Enregistrement enregistrement = enregistrementRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Enregistrement " + id + " introuvable"));
        enregistrement.setStatut(StatutEnregistrement.ANALYZED);
        enregistrementRepository.save(enregistrement);
    }

    public List<Enregistrement> recupererTous() {
        return enregistrementRepository.findAll();
    }

    public Optional<Enregistrement> recupererParId(Long id) {
        return enregistrementRepository.findById(id).map(this::completerLangue);
    }

    // La voix de l'apprenant, pour que le formateur l'ecoute avant de noter
    public Resource lireAudio(Long id) {
        Enregistrement enregistrement = completerLangue(trouver(id));
        accesAudio.verifier(enregistrement);
        return stockageAudio.lire(enregistrement.getCheminStockage());
    }

    // Les anciens enregistrements n'ont pas de langue : on la demande une fois a content-service
    private Enregistrement completerLangue(Enregistrement enregistrement) {
        if (enregistrement.getLangue() != null) {
            return enregistrement;
        }
        try {
            enregistrement.setLangue(contentClient.obtenirSujet(enregistrement.getSujetId()).getLangue());
            return enregistrementRepository.save(enregistrement);
        } catch (FeignException e) {
            return enregistrement; // sujet supprime ou content-service arrete : la langue reste inconnue
        }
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

    @Transactional
    public Enregistrement modifier(Long id, Enregistrement modification) {
        Enregistrement enregistrement = trouver(id);
        if (modification.getNomFichier() != null) {
            enregistrement.setNomFichier(modification.getNomFichier());
        }
        if (modification.getDureeSecondes() != null) {
            if (modification.getDureeSecondes() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "dureeSecondes doit etre positive");
            }
            enregistrement.setDureeSecondes(modification.getDureeSecondes());
        }
        return enregistrementRepository.save(enregistrement);
    }

    @Transactional
    public void supprimer(Long id) {
        Enregistrement enregistrement = trouver(id);
        consentementRepository.findByEnregistrement_Id(id).ifPresent(consentementRepository::delete);
        enregistrementRepository.delete(enregistrement);
        stockageAudio.supprimer(enregistrement.getCheminStockage()); // la voix est une donnee personnelle
    }

    private Enregistrement trouver(Long id) {
        return enregistrementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Enregistrement " + id + " introuvable"));
    }
}
