package tn.esprit.speakup.exam.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import tn.esprit.speakup.exam.client.ContentClient;
import tn.esprit.speakup.exam.dto.SessionRequest;
import tn.esprit.speakup.exam.dto.SessionResponse;
import tn.esprit.speakup.exam.dto.SujetDto;
import tn.esprit.speakup.exam.model.EtapeSession;
import tn.esprit.speakup.exam.model.SessionExamen;
import tn.esprit.speakup.exam.model.enums.StatutSession;
import tn.esprit.speakup.exam.repository.SessionExamenRepository;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final ContentClient contentClient;
    private final SessionExamenRepository repository;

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
        List<String> relances = sujet.relances() == null ? List.of() : sujet.relances();
        for (int i = 0; i < relances.size(); i++) {
            session.getEtapes().add(EtapeSession.builder()
                    .ordre(i + 1)
                    .questionTexte(relances.get(i))
                    .sessionExamen(session)
                    .build());
        }

        // 4. Sauvegarde (cascade ALL : les étapes sont enregistrées avec la session)
        SessionExamen saved = repository.save(session);
        return new SessionResponse(saved.getId(), saved.getStatut(), sujet);
    }
}