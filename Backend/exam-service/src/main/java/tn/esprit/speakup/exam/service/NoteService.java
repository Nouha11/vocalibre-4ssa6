package tn.esprit.speakup.exam.service;

import java.util.List;
import java.util.function.ToDoubleFunction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import feign.FeignException;
import feign.RetryableException;
import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.client.FeedbackClient;
import tn.esprit.speakup.exam.dto.CorrectionDto;
import tn.esprit.speakup.exam.dto.SessionDto;
import tn.esprit.speakup.exam.exception.ConflictException;
import tn.esprit.speakup.exam.exception.ResourceNotFoundException;
import tn.esprit.speakup.exam.exception.ServiceIndisponibleException;
import tn.esprit.speakup.exam.model.AnalyseRecue;
import tn.esprit.speakup.exam.model.EtapeSession;
import tn.esprit.speakup.exam.model.NoteExamen;
import tn.esprit.speakup.exam.model.SessionExamen;
import tn.esprit.speakup.exam.model.enums.StatutSession;
import tn.esprit.speakup.exam.producer.ExamGradedProducer;
import tn.esprit.speakup.exam.repository.AnalyseRecueRepository;
import tn.esprit.speakup.exam.repository.EtapeSessionRepository;
import tn.esprit.speakup.exam.repository.SessionExamenRepository;

/** La note d'une épreuve : estimée par l'IA (analysis), validée à partir des corrections (feedback). */
@Service
@RequiredArgsConstructor
public class NoteService {

    private static final Logger log = LoggerFactory.getLogger(NoteService.class);

    private final SessionExamenRepository sessionRepository;
    private final EtapeSessionRepository etapeRepository;
    private final AnalyseRecueRepository analyseRecueRepository;
    private final FeedbackClient feedbackClient;
    private final ExamGradedProducer examGradedProducer;

    // ---------- analysis.completed : garder l'analyse, puis l'appliquer à son étape ----------

    @Transactional
    public void enregistrerAnalyse(String analyseId, Long enregistrementId, double prononciation,
                                   double fluidite, double intonation, double lexique,
                                   double grammaire, double coherence) {

        analyseRecueRepository.save(new AnalyseRecue(enregistrementId, analyseId, prononciation,
                fluidite, intonation, lexique, grammaire, coherence));
    }

    /**
     * Appelée après la réception de l'analyse ET après l'association de la réponse :
     * l'ordre d'arrivée des deux n'a donc pas d'importance.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void appliquerAnalyse(Long enregistrementId) {

        EtapeSession etape = etapeRepository.findByEnregistrementId(enregistrementId).orElse(null);
        if (etape == null) {
            // enregistrement d'entraînement, ou réponse pas encore associée à la session
            log.info("Enregistrement {} : pas (encore) associé à une épreuve", enregistrementId);
            return;
        }
        AnalyseRecue analyse = analyseRecueRepository.findById(enregistrementId).orElse(null);
        if (analyse == null) {
            return; // l'analyse n'est pas encore arrivée
        }
        Long sessionId = etape.getSessionExamen().getId();
        sessionRepository.verrouiller(sessionId);
        SessionExamen session = sessionRepository.findById(sessionId).orElseThrow();
        String analyseId = analyse.getAnalyseId();
        if (analyseId.equals(etape.getAnalyseId())) {
            log.info("analysis.completed déjà traité (analyseId={}) : ignoré", analyseId);
            return; // message reçu deux fois
        }

        etape.setAnalyseId(analyseId);
        etape.setPrononciation(analyse.getPrononciation());
        etape.setFluidite(analyse.getFluidite());
        etape.setIntonation(analyse.getIntonation());
        etape.setLexique(analyse.getLexique());
        etape.setGrammaire(analyse.getGrammaire());
        etape.setCoherence(analyse.getCoherence());

        boolean toutesAnalysees = session.getEtapes().stream().allMatch(e -> e.getAnalyseId() != null);
        if (toutesAnalysees) {
            calculerNoteEstimee(session);
        }
        sessionRepository.save(session);
    }

    // Dossier technique §7.4 : scores IA sur 0-100. Moyenne de chaque critère sur toutes les étapes,
    // puis moyenne pondérée des 6 critères, ramenée sur 20.
    static final double POIDS_PRONONCIATION = 0.20, POIDS_FLUIDITE = 0.20, POIDS_GRAMMAIRE = 0.20,
            POIDS_LEXIQUE = 0.15, POIDS_COHERENCE = 0.15, POIDS_INTONATION = 0.10;

    private void calculerNoteEstimee(SessionExamen session) {
        List<EtapeSession> etapes = session.getEtapes();
        NoteExamen note = noteDe(session);
        note.setPrononciation(moyenne(etapes, EtapeSession::getPrononciation));
        note.setFluidite(moyenne(etapes, EtapeSession::getFluidite));
        note.setIntonation(moyenne(etapes, EtapeSession::getIntonation));
        note.setLexique(moyenne(etapes, EtapeSession::getLexique));
        note.setGrammaire(moyenne(etapes, EtapeSession::getGrammaire));
        note.setCoherence(moyenne(etapes, EtapeSession::getCoherence));
        double sur100 = note.getPrononciation() * POIDS_PRONONCIATION
                + note.getFluidite() * POIDS_FLUIDITE
                + note.getGrammaire() * POIDS_GRAMMAIRE
                + note.getLexique() * POIDS_LEXIQUE
                + note.getCoherence() * POIDS_COHERENCE
                + note.getIntonation() * POIDS_INTONATION;
        note.setNoteEstimee(arrondir(sur100 / 5.0)); // 100 -> 20

        if (session.getStatut() != StatutSession.VALIDEE) {
            session.setStatut(StatutSession.NOTEE);
        }
    }

    // ---------- Validation de la note à partir des corrections du formateur ----------

    /**
     * Pour chaque étape : lire la correction de son enregistrement dans feedback-service.
     * Il manque une correction, ou elle n'est pas VALIDEE -> 409.
     * Sinon noteAjusteeFormateur = moyenne des noteGlobale, puis publication de exam.graded.
     * feedback-service arrêté -> 503.
     */
    @Transactional
    public SessionDto validerNote(Long sessionId) {
        SessionExamen session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session " + sessionId + " introuvable"));

        if (session.getEtapes().isEmpty()) {
            throw new ConflictException("La session " + sessionId + " n'a aucune étape");
        }

        double somme = 0;
        for (EtapeSession etape : session.getEtapes()) {
            if (etape.getEnregistrementId() == null) {
                throw new ConflictException("L'étape " + etape.getOrdre() + " n'a pas d'enregistrement");
            }
            CorrectionDto correction = lireCorrection(etape.getEnregistrementId());
            if (correction == null) {
                throw new ConflictException("Étape " + etape.getOrdre() + " : aucune correction pour l'enregistrement "
                        + etape.getEnregistrementId());
            }
            if (!"VALIDEE".equals(correction.statut())) {
                throw new ConflictException("Étape " + etape.getOrdre() + " : la correction "
                        + correction.id() + " n'est pas VALIDEE");
            }
            somme += correction.noteGlobale();
        }
        double noteFinale = arrondir(somme / session.getEtapes().size());

        NoteExamen note = noteDe(session);
        boolean aPublier = !note.isEvenementPublie() || !Double.valueOf(noteFinale).equals(note.getNoteAjusteeFormateur());
        note.setNoteAjusteeFormateur(noteFinale);
        note.setValidee(true);
        session.setStatut(StatutSession.VALIDEE);
        SessionExamen saved = sessionRepository.save(session);

        // exam.graded : après le save(), une seule fois par note (pas de doublon si on revalide la même note)
        if (aPublier) {
            examGradedProducer.publier(saved, noteFinale);
            note.setEvenementPublie(true);
        }
        return SessionDto.from(saved);
    }

    // Appel synchrone Feign -> feedback-service
    private CorrectionDto lireCorrection(Long enregistrementId) {
        try {
            List<CorrectionDto> corrections = feedbackClient.correctionsParEnregistrement(enregistrementId);
            return (corrections == null || corrections.isEmpty()) ? null : corrections.get(0);
        } catch (RetryableException | FeignException.ServiceUnavailable e) {
            // connexion refusée, ou feedback-service absent d'Eureka
            throw new ServiceIndisponibleException("feedback-service indisponible");
        }
    }

    // ---------- Outils ----------

    // La NoteExamen est créée à la première note (estimée ou validée)
    private NoteExamen noteDe(SessionExamen session) {
        if (session.getNoteExamen() == null) {
            NoteExamen note = new NoteExamen();
            note.setSessionExamen(session);
            session.setNoteExamen(note);
        }
        return session.getNoteExamen();
    }

    private double moyenne(List<EtapeSession> etapes, ToDoubleFunction<EtapeSession> critere) {
        return arrondir(etapes.stream().mapToDouble(critere).average().orElse(0));
    }

    private double arrondir(double valeur) {
        return Math.round(valeur * 100) / 100.0;
    }
}
