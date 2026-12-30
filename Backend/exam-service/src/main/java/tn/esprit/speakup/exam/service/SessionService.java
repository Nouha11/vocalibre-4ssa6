package tn.esprit.speakup.exam.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.client.ContentClient;
import tn.esprit.speakup.exam.dto.ReponseRequest;
import tn.esprit.speakup.exam.dto.SessionDto;
import tn.esprit.speakup.exam.dto.SessionRequest;
import tn.esprit.speakup.exam.dto.SessionResponse;
import tn.esprit.speakup.exam.dto.SessionUpdateRequest;
import tn.esprit.speakup.exam.dto.SujetDto;
import tn.esprit.speakup.exam.exception.ConflictException;
import tn.esprit.speakup.exam.exception.ResourceNotFoundException;
import tn.esprit.speakup.exam.model.EtapeSession;
import tn.esprit.speakup.exam.model.SessionExamen;
import tn.esprit.speakup.exam.model.enums.StatutSession;
import tn.esprit.speakup.exam.repository.EtapeSessionRepository;
import tn.esprit.speakup.exam.repository.SessionExamenRepository;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final ContentClient contentClient;
    private final SessionExamenRepository repository;
    private final EtapeSessionRepository etapeRepository;

    public SessionResponse creer(SessionRequest req) {

        // 1. Appel synchrone Feign -> content-service (tirage d'un sujet)
        SujetDto sujet = contentClient.sujetAleatoire(
                req.langue().name(), req.niveauVise(), req.typeTache());

        // 2. Création de la session
        SessionExamen session = SessionExamen.builder()
                .apprenantId(req.apprenantId())
                .sujetId(sujet.id())
                .langue(req.langue())
                .certification(req.certification())
                .niveauVise(req.niveauVise())
                .statut(StatutSession.CREEE)
                .build();
        session.setEtapes(new ArrayList<>()); // @Builder ignore l'initialiseur : sans ça, etapes = null

        // 3. Une étape par question de relance du sujet
        ajouterEtapes(session, sujet);

        // 4. Sauvegarde (cascade ALL : les étapes sont enregistrées avec la session)
        SessionExamen saved = repository.save(session);
        return new SessionResponse(saved.getId(), saved.getStatut(), sujet);
    }

    // Modifier une session pas encore commencée. Le sujet dépend de la langue et du niveau :
    // on en tire donc un nouveau, et les étapes sont recréées avec ses questions.
    @Transactional
    public SessionResponse modifier(Long id, SessionUpdateRequest req) {
        SessionExamen session = trouver(id);
        verifierStatut(session, StatutSession.CREEE);

        SujetDto sujet = contentClient.sujetAleatoire(
                req.langue().name(), req.niveauVise(), req.typeTache());

        session.setLangue(req.langue());
        session.setCertification(req.certification());
        session.setNiveauVise(req.niveauVise());
        session.setSujetId(sujet.id());
        session.getEtapes().clear(); // orphanRemoval : les anciennes étapes sont supprimées de la base
        ajouterEtapes(session, sujet);

        SessionExamen saved = repository.save(session);
        return new SessionResponse(saved.getId(), saved.getStatut(), sujet);
    }

    private void ajouterEtapes(SessionExamen session, SujetDto sujet) {
        List<String> relances = sujet.relances() == null ? List.of() : sujet.relances();
        for (int i = 0; i < relances.size(); i++) {
            session.getEtapes().add(EtapeSession.builder()
                    .ordre(i + 1)
                    .questionTexte(relances.get(i))
                    .sessionExamen(session)
                    .build());
        }
    }

    // Historique d'un apprenant (appelé par certification-service), ou toutes les sessions
    @Transactional(readOnly = true)
    public List<SessionDto> lister(String apprenantId) {
        List<SessionExamen> sessions = apprenantId == null
                ? repository.findAll()
                : repository.findByApprenantId(apprenantId);
        return sessions.stream().map(SessionDto::from).toList();
    }

    @Transactional(readOnly = true)
    public SessionDto detail(Long id) {
        return SessionDto.from(trouver(id));
    }

    // CREEE -> EN_PREPARATION
    @Transactional
    public SessionDto demarrerPreparation(Long id) {
        SessionExamen session = trouver(id);
        verifierStatut(session, StatutSession.CREEE);
        session.setStatut(StatutSession.EN_PREPARATION);
        session.setDebutPreparation(LocalDateTime.now());
        return SessionDto.from(repository.save(session));
    }

    // EN_PREPARATION -> EN_PASSAGE
    @Transactional
    public SessionDto demarrerPassage(Long id) {
        SessionExamen session = trouver(id);
        verifierStatut(session, StatutSession.EN_PREPARATION);
        session.setStatut(StatutSession.EN_PASSAGE);
        session.setDebutPassage(LocalDateTime.now());
        return SessionDto.from(repository.save(session));
    }

    private void verifierStatut(SessionExamen session, StatutSession attendu) {
        if (session.getStatut() != attendu) {
            throw new ConflictException("La session " + session.getId() + " est au statut "
                    + session.getStatut() + " (attendu : " + attendu + ")");
        }
    }

    // Rattache l'enregistrement (recording-service) à une étape de la session
    @Transactional
    public SessionDto associerReponse(Long sessionId, ReponseRequest req) {
        SessionExamen session = trouver(sessionId);
        if (session.getStatut() == StatutSession.CREEE || session.getStatut() == StatutSession.EN_PREPARATION) {
            throw new ConflictException("Le passage de la session " + sessionId + " n'a pas commencé");
        }
        EtapeSession etape = session.getEtapes().stream()
                .filter(e -> e.getOrdre() == req.ordre())
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question " + req.ordre() + " introuvable dans la session " + sessionId));
        if (etape.getEnregistrementId() != null) {
            throw new ConflictException("L'étape " + etape.getOrdre() + " a déjà un enregistrement");
        }
        if (etapeRepository.findByEnregistrementId(req.enregistrementId()).isPresent()) {
            throw new ConflictException("L'enregistrement " + req.enregistrementId() + " est déjà associé à une étape");
        }
        etape.setEnregistrementId(req.enregistrementId());
        session.setStatut(StatutSession.EN_ANALYSE); // l'analyse IA arrivera par analysis.completed
        return SessionDto.from(repository.save(session));
    }

    private SessionExamen trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session " + id + " introuvable"));
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }
}
