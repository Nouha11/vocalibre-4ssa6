package tn.esprit.speakup.certificationservice.services;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.speakup.certificationservice.clients.ExamClient;
import tn.esprit.speakup.certificationservice.dto.AttestationRequest;
import tn.esprit.speakup.certificationservice.dto.AttestationResponse;
import tn.esprit.speakup.certificationservice.dto.NiveauEstimeResponse;
import tn.esprit.speakup.certificationservice.dto.SessionExamenDto;
import tn.esprit.speakup.certificationservice.entities.Attestation;
import tn.esprit.speakup.certificationservice.entities.EvenementTraite;
import tn.esprit.speakup.certificationservice.entities.NiveauEstime;
import tn.esprit.speakup.certificationservice.entities.RegleValidation;
import tn.esprit.speakup.certificationservice.enums.Langue;
import tn.esprit.speakup.certificationservice.enums.NiveauCECRL;
import tn.esprit.speakup.certificationservice.enums.StatutAttestation;
import tn.esprit.speakup.certificationservice.exceptions.ServiceIndisponibleException;
import tn.esprit.speakup.certificationservice.producer.LevelEstimatedProducer;
import tn.esprit.speakup.certificationservice.repositories.AttestationRepository;
import tn.esprit.speakup.certificationservice.repositories.EvenementTraiteRepository;
import tn.esprit.speakup.certificationservice.repositories.NiveauEstimeRepository;
import tn.esprit.speakup.certificationservice.repositories.RegleValidationRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Implémentation principale de la logique métier de MS5.
 *
 * <p>Interactions synchrones (OpenFeign – ajoutées en S5-S7) :
 *   <ul>
 *     <li>exam-service → GET /api/sessions?apprenantId= (épreuves validées et leurs notes, pour l'éligibilité)</li>
 *   </ul>
 *
 * <p>Interaction asynchrone (RabbitMQ – ajoutée en S6) :
 *   L'événement exam.graded est consommé par {@code ExamGradedListener}
 *   qui appelle {@link #mettreAJourNiveauEstime}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CertificationServiceImpl implements ICertificationService {

    private final AttestationRepository     attestationRepo;
    private final NiveauEstimeRepository    niveauEstimeRepo;
    private final RegleValidationRepository regleRepo;
    private final EvenementTraiteRepository evenementTraiteRepo;
    private final ExamClient                examClient;
    private final LevelEstimatedProducer    levelEstimatedProducer;

    // ── Attestations ──────────────────────────────────────────────────────────

    @Override
    @Transactional
    public AttestationResponse emettreAttestation(AttestationRequest request) {

        // 1. Récupérer le dernier niveau estimé (lu en base H2)
        NiveauEstime niveauEstime = niveauEstimeRepo
                .findFirstByApprenantIdAndLangueOrderByDateEstimationDesc(
                        request.apprenantId(), request.langue())
                .orElseThrow(() -> new IllegalStateException(
                        "Aucun niveau estimé trouvé pour l'apprenant : " + request.apprenantId()));

        // 2. Récupérer la règle d'éligibilité pour ce niveau
        RegleValidation regle = regleRepo.findByNiveau(niveauEstime.getNiveau())
                .orElseThrow(() -> new IllegalStateException(
                        "Aucune règle définie pour le niveau : " + niveauEstime.getNiveau()));

        // 3. Vérifier auprès de exam-service que l'apprenant a assez d'épreuves réussies
        verifierEpreuvesReussies(request.apprenantId(), request.langue(), regle);

        log.info("Éligibilité validée – apprenant={} niveau={} règle={}pts/{}sessions",
                request.apprenantId(), niveauEstime.getNiveau(),
                regle.getNoteMinimale(), regle.getNbSessionsMin());

        // 3. Nom de l'apprenant (identité gérée par Keycloak ; nom figé pour la démo)
        String nomApprenant = "Apprenant-" + request.apprenantId();

        // 4. Générer le numéro et le code de vérification
        String numero         = "CERT-" + LocalDateTime.now().getYear() + "-" +
                                String.format("%05d", (long)(Math.random() * 99999));
        String codeVerif      = UUID.randomUUID().toString().replace("-", "").toUpperCase();

        // 5. Simuler génération PDF + QR code (sera implémenté avec iText/ZXing en S7)
        log.info("PDF + QR code générés pour l'attestation {}", numero);

        // 6. Persister l'attestation
        Attestation attestation = Attestation.builder()
                .numero(numero)
                .apprenantId(request.apprenantId())
                .nomApprenant(nomApprenant)
                .langue(request.langue())
                .niveauAtteint(niveauEstime.getNiveau())
                .dateEmission(LocalDateTime.now())
                .codeVerification(codeVerif)
                .statut(StatutAttestation.EMISE)
                .build();

        return toResponse(attestationRepo.save(attestation));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttestationResponse> getAttestationsByApprenant(String apprenantId) {
        return attestationRepo.findByApprenantId(apprenantId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AttestationResponse verifierAttestation(String codeVerification) {
        return attestationRepo.findByCodeVerification(codeVerification)
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Code de vérification invalide : " + codeVerification));
    }

    @Override
    @Transactional
    public AttestationResponse revoquerAttestation(Long id) {
        Attestation attestation = attestationRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Attestation introuvable : " + id));
        attestation.setStatut(StatutAttestation.REVOQUEE);
        return toResponse(attestationRepo.save(attestation));
    }

    // ── Niveau estimé ─────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public NiveauEstimeResponse getNiveauEstime(String apprenantId, Langue langue) {
        NiveauEstime ne = niveauEstimeRepo
                .findFirstByApprenantIdAndLangueOrderByDateEstimationDesc(apprenantId, langue)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Niveau estimé introuvable pour apprenant=" + apprenantId
                        + " langue=" + langue));
        return toNiveauResponse(ne);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NiveauEstimeResponse> getAllNiveauxEstimes(String apprenantId) {
        return niveauEstimeRepo.findByApprenantId(apprenantId)
                .stream()
                .map(this::toNiveauResponse)
                .toList();
    }

    @Override
    @Transactional
    public void mettreAJourNiveauEstime(String apprenantId, Langue langue,
                                         NiveauCECRL niveau, Long sessionId) {
        // Cherche un enregistrement existant ou en crée un nouveau
        NiveauEstime ne = niveauEstimeRepo
                .findFirstByApprenantIdAndLangueOrderByDateEstimationDesc(apprenantId, langue)
                .orElseGet(() -> NiveauEstime.builder()
                        .apprenantId(apprenantId)
                        .langue(langue)
                        .build());

        ne.setNiveau(niveau);
        ne.setDateEstimation(LocalDateTime.now());
        ne.setSourceSessionId(sessionId);

        NiveauEstime saved = niveauEstimeRepo.save(ne);
        log.info("NiveauEstime mis à jour – apprenant={} langue={} niveau={} session={}",
                apprenantId, langue, niveau, sessionId);
        levelEstimatedProducer.publier(saved);
    }

    @Override
    @Transactional
    public void traiterExamGraded(String eventId, Long sessionId, String apprenantId,
                                  Langue langue, NiveauCECRL niveauVise, double noteFinale) {
        if (eventId != null && !eventId.isBlank() && evenementTraiteRepo.existsById(eventId)) {
            log.info("exam.graded déjà traité (eventId={}) : ignoré", eventId);
            return;
        }

        double seuil = regleRepo.findByNiveau(niveauVise)
                .map(RegleValidation::getNoteMinimale)
                .orElse(10.0);

        if (noteFinale >= seuil) {
            NiveauCECRL niveauCible = niveauEstimeRepo
                    .findFirstByApprenantIdAndLangueOrderByDateEstimationDesc(apprenantId, langue)
                    .map(existing -> existing.getNiveau().ordinal() > niveauVise.ordinal()
                            ? existing.getNiveau()
                            : niveauVise)
                    .orElse(niveauVise);
            mettreAJourNiveauEstime(apprenantId, langue, niveauCible, sessionId);
        } else {
            log.info("Note {} insuffisante pour valider le niveau {} (seuil={}) – apprenant={}",
                    noteFinale, niveauVise, seuil, apprenantId);
        }

        if (eventId != null && !eventId.isBlank()) {
            evenementTraiteRepo.save(new EvenementTraite(eventId, "exam.graded", LocalDateTime.now()));
        }
    }

    // ── Vérification exam-service ─────────────────────────────────────────────

    private void verifierEpreuvesReussies(String apprenantId, Langue langue, RegleValidation regle) {
        List<SessionExamenDto> sessions;
        try {
            sessions = examClient.getSessionsByApprenant(apprenantId);
        } catch (FeignException ex) {
            log.error("Erreur lors de l'appel à exam-service pour l'apprenant={} : {}",
                    apprenantId, ex.getMessage());
            throw new ServiceIndisponibleException(
                    "Impossible de vérifier les épreuves auprès de exam-service pour l'apprenant : " + apprenantId,
                    ex);
        }

        long nbEpreuvesReussies = (sessions == null ? List.<SessionExamenDto>of() : sessions)
                .stream()
                .filter(session -> session != null && session.id() != null)
                .filter(session -> apprenantId.equals(session.apprenantId()))
                .filter(session -> regle.getNiveau().name().equalsIgnoreCase(session.niveauVise()))
                .filter(session -> isEpreuveReussie(session, langue, regle.getNoteMinimale()))
                .map(SessionExamenDto::id)
                .distinct()
                .count();

        if (nbEpreuvesReussies < regle.getNbSessionsMin()) {
            throw new IllegalStateException(String.format(
                    "Éligibilité non atteinte pour %s (%s) : %d/%d épreuves réussies avec note >= %.1f",
                    apprenantId,
                    regle.getNiveau(),
                    nbEpreuvesReussies,
                    regle.getNbSessionsMin(),
                    regle.getNoteMinimale()));
        }
    }

    private boolean isEpreuveReussie(SessionExamenDto session, Langue langue, Double noteMinimale) {
        if (session == null || session.noteExamen() == null) {
            return false;
        }
        if (session.langue() != langue) {
            return false;
        }
        if (Boolean.FALSE.equals(session.noteExamen().validee())) {
            return false;
        }
        boolean statutValide = "VALIDEE".equalsIgnoreCase(session.statut());
        boolean noteValidee = Boolean.TRUE.equals(session.noteExamen().validee());
        if (!statutValide && !noteValidee) {
            return false;
        }
        Double noteFinale = session.noteExamen().noteFinale();
        return noteFinale != null && noteFinale >= noteMinimale;
    }

    // ── Mappers privés ────────────────────────────────────────────────────────

    private AttestationResponse toResponse(Attestation a) {
        return new AttestationResponse(
                a.getId(), a.getNumero(), a.getApprenantId(), a.getNomApprenant(),
                a.getLangue(), a.getNiveauAtteint(), a.getDateEmission(),
                a.getCodeVerification(), a.getStatut()
        );
    }

    private NiveauEstimeResponse toNiveauResponse(NiveauEstime ne) {
        return new NiveauEstimeResponse(
                ne.getId(), ne.getApprenantId(), ne.getLangue(),
                ne.getNiveau(), ne.getDateEstimation(), ne.getSourceSessionId()
        );
    }
}
