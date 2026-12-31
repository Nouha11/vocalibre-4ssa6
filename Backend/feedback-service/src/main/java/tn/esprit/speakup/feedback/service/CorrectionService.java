package tn.esprit.speakup.feedback.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.speakup.feedback.client.RecordingClient;
import tn.esprit.speakup.feedback.dto.CorrectionDetail;
import tn.esprit.speakup.feedback.dto.CorrectionRequest;
import tn.esprit.speakup.feedback.dto.CorrectionUpdateRequest;
import tn.esprit.speakup.feedback.dto.EnregistrementDto;
import tn.esprit.speakup.feedback.entity.Correction;
import tn.esprit.speakup.feedback.exception.BadRequestException;
import tn.esprit.speakup.feedback.exception.ConflictException;
import tn.esprit.speakup.feedback.exception.ResourceNotFoundException;
import tn.esprit.speakup.feedback.entity.enums.StatutCorrection;
import tn.esprit.speakup.feedback.producer.CorrectionProducer;
import tn.esprit.speakup.feedback.repository.CorrectionRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CorrectionService {

    private final CorrectionRepository repository;
    private final RecordingClient recordingClient;
    private final CorrectionProducer correctionProducer;
    private final LangueFormateur langueFormateur;

    /** Liste des corrections, filtres facultatifs enregistrementId et formateurId. */
    public List<Correction> lister(Long enregistrementId, String formateurId) {
        return repository.findAll().stream()
                .filter(c -> enregistrementId == null || c.getEnregistrementId().equals(enregistrementId))
                .filter(c -> formateurId == null || c.getFormateurId().equals(formateurId))
                .toList();
    }

    public Correction trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Correction " + id + " introuvable"));
    }

    /** Une correction enrichie avec son enregistrement (appel Feign vers recording-service). */
    public CorrectionDetail detail(Long id) {
        Correction correction = trouver(id);
        EnregistrementDto enregistrement = recordingClient.findById(correction.getEnregistrementId());
        return new CorrectionDetail(correction, enregistrement);
    }

    /**
     * Creation d'une correction. Regles :
     * 1. l'enregistrement doit exister (appel RecordingClient), sinon 404 ;
     * 2. l'enregistrement doit avoir ete analyse (statut ANALYZED), sinon 409 ;
     * 3. un enregistrement n'est corrige qu'une seule fois (une seule note formateur par enregistrement), sinon 409 ;
     * 4. dateCorrection ne peut pas etre dans le futur, sinon 400 ;
     * 5. un formateur corrige seulement les enregistrements de sa langue, sinon 403 ;
     * (les notes doivent etre entre 0 et 20 : verifie par @Valid, sinon 400).
     * Pas de @Transactional ici : save() valide la correction en base avant l'envoi du message,
     * car exam-service relit la correction des qu'il recoit correction.validee.
     */
    public Correction creer(CorrectionRequest req, String formateurId) {
        // Regle 1 : FeignException.NotFound (404) si l'enregistrement n'existe pas
        EnregistrementDto enregistrement = recordingClient.findById(req.enregistrementId());

        // Regle 5
        langueFormateur.verifier(enregistrement.langue());

        // Regle 2
        if (!"ANALYZED".equals(enregistrement.statut())) {
            throw new ConflictException("L'enregistrement " + enregistrement.id()
                    + " n'a pas encore ete analyse (statut " + enregistrement.statut() + ")");
        }

        // Regle 3
        if (repository.existsByEnregistrementId(req.enregistrementId())) {
            throw new ConflictException("L'enregistrement " + req.enregistrementId() + " a deja ete corrige");
        }

        // Regle 4
        verifierDate(req.dateCorrection());

        Correction correction = Correction.builder()
                .enregistrementId(req.enregistrementId())
                .formateurId(formateurId)
                .prononciation(req.prononciation())
                .fluidite(req.fluidite())
                .intonation(req.intonation())
                .lexique(req.lexique())
                .grammaire(req.grammaire())
                .coherence(req.coherence())
                .commentaireGeneral(req.commentaireGeneral())
                .dateCorrection(req.dateCorrection())
                .statut(req.statut())
                .build();

        // Sauvegarde en H2
        Correction savedCorrection = repository.save(correction);

        // Publication asynchrone dans RabbitMQ (seulement si la correction est validee)
        if (savedCorrection.getStatut() == StatutCorrection.VALIDEE) {
            correctionProducer.envoyerNotification(construireMessage(savedCorrection));
        }

        // Reponse REST habituelle
        return savedCorrection;
    }

    /** Modifier les notes, le commentaire, la date ou le statut (champs absents : inchanges). */
    public Correction modifier(Long id, CorrectionUpdateRequest req) {
        Correction c = trouver(id);
        verifierLangue(c);
        verifierDate(req.dateCorrection());
        boolean dejaValidee = c.getStatut() == StatutCorrection.VALIDEE;

        if (req.prononciation() != null) c.setPrononciation(req.prononciation());
        if (req.fluidite() != null) c.setFluidite(req.fluidite());
        if (req.intonation() != null) c.setIntonation(req.intonation());
        if (req.lexique() != null) c.setLexique(req.lexique());
        if (req.grammaire() != null) c.setGrammaire(req.grammaire());
        if (req.coherence() != null) c.setCoherence(req.coherence());
        if (req.commentaireGeneral() != null && !req.commentaireGeneral().isBlank()) {
            c.setCommentaireGeneral(req.commentaireGeneral());
        }
        if (req.dateCorrection() != null) c.setDateCorrection(req.dateCorrection());
        if (req.statut() != null) c.setStatut(req.statut());

        // Sauvegarde en H2 (flush : noteGlobale est recalculee avant l'envoi)
        Correction savedCorrection = repository.saveAndFlush(c);

        // Publication asynchrone dans RabbitMQ quand la correction passe a VALIDEE
        if (!dejaValidee && savedCorrection.getStatut() == StatutCorrection.VALIDEE) {
            correctionProducer.envoyerNotification(construireMessage(savedCorrection));
        }

        return savedCorrection;
    }

    /** Message de l'evenement correction.validee : un String contenant un petit JSON. */
    private String construireMessage(Correction c) {
        return "{\"eventId\":\"" + UUID.randomUUID() + "\""
                + ",\"correctionId\":" + c.getId()
                + ",\"enregistrementId\":" + c.getEnregistrementId()
                + ",\"formateurId\":\"" + c.getFormateurId() + "\""
                + ",\"noteGlobale\":" + c.getNoteGlobale()
                + "}";
    }

    @Transactional
    public void supprimer(Long id) {
        Correction c = trouver(id);
        verifierLangue(c);
        repository.delete(c);
    }

    // Regle 5 pour une correction qui existe deja
    private void verifierLangue(Correction c) {
        String langue;
        try {
            langue = recordingClient.findById(c.getEnregistrementId()).langue();
        } catch (FeignException.NotFound e) {
            langue = null; // enregistrement supprime : seul l'ADMIN peut encore toucher a la correction
        }
        langueFormateur.verifier(langue);
    }

    private void verifierDate(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new BadRequestException("La date de correction ne peut pas etre dans le futur");
        }
    }
}
