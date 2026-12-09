package tn.esprit.speakup.feedback.service;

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
import tn.esprit.speakup.feedback.repository.CorrectionRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CorrectionService {

    private final CorrectionRepository repository;
    private final RecordingClient recordingClient;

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
     * 3. un formateur ne corrige qu'une fois le meme enregistrement, sinon 409 ;
     * 4. dateCorrection ne peut pas etre dans le futur, sinon 400 ;
     * (les notes doivent etre entre 0 et 20 : verifie par @Valid, sinon 400).
     */
    @Transactional
    public Correction creer(CorrectionRequest req) {
        // Regle 1 : FeignException.NotFound (404) si l'enregistrement n'existe pas
        EnregistrementDto enregistrement = recordingClient.findById(req.enregistrementId());

        // Regle 2
        if (!"ANALYZED".equals(enregistrement.statut())) {
            throw new ConflictException("L'enregistrement " + enregistrement.id()
                    + " n'a pas encore ete analyse (statut " + enregistrement.statut() + ")");
        }

        // Regle 3
        if (repository.existsByEnregistrementIdAndFormateurId(req.enregistrementId(), req.formateurId())) {
            throw new ConflictException("Le formateur " + req.formateurId()
                    + " a deja corrige l'enregistrement " + req.enregistrementId());
        }

        // Regle 4
        verifierDate(req.dateCorrection());

        Correction correction = Correction.builder()
                .enregistrementId(req.enregistrementId())
                .formateurId(req.formateurId())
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
        return repository.save(correction);
    }

    /** Modifier les notes, le commentaire, la date ou le statut (champs absents : inchanges). */
    @Transactional
    public Correction modifier(Long id, CorrectionUpdateRequest req) {
        Correction c = trouver(id);
        verifierDate(req.dateCorrection());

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
        return repository.save(c);
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    private void verifierDate(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new BadRequestException("La date de correction ne peut pas etre dans le futur");
        }
    }
}
