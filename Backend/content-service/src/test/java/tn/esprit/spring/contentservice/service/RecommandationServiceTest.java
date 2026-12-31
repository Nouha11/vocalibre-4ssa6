package tn.esprit.spring.contentservice.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.esprit.spring.contentservice.client.AnalysisClient;
import tn.esprit.spring.contentservice.dto.ErreurDto;
import tn.esprit.spring.contentservice.dto.Recommandation;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.TypeErreur;
import tn.esprit.spring.contentservice.repository.SujetOralRepository;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommandationServiceTest {

    @Mock AnalysisClient analysisClient;
    @Mock SujetOralRepository sujetRepository;

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void lErreurLaPlusFrequenteEstTraiteeEnPremier() {
        connecter("APPRENANT", 1L);
        when(analysisClient.erreursApprenant("1")).thenReturn(List.of(
                new ErreurDto(Langue.FR, TypeErreur.LEXIQUE, 2),
                new ErreurDto(Langue.FR, TypeErreur.GRAMMAIRE, 7)));
        when(sujetRepository.findAll()).thenReturn(List.of(
                sujet(Langue.FR, TypeErreur.LEXIQUE), sujet(Langue.FR, TypeErreur.GRAMMAIRE),
                sujet(Langue.EN, TypeErreur.GRAMMAIRE)));

        List<Recommandation> resultat = service().recommander("1", null);

        // le sujet anglais n'est pas propose pour une erreur faite en francais
        assertEquals(List.of(TypeErreur.GRAMMAIRE, TypeErreur.LEXIQUE),
                resultat.stream().map(Recommandation::erreurCiblee).toList());
    }

    @Test
    void unApprenantNeVoitPasLesRecommandationsDUnAutre_403() {
        connecter("APPRENANT", 1L);
        assertThrows(AccessDeniedException.class, () -> service().recommander("2", null));
        verifyNoInteractions(analysisClient);
    }

    @Test
    void unFormateurVoitCellesDeTousLesApprenants() {
        connecter("FORMATEUR", 10L);
        assertDoesNotThrow(() -> service().recommander("2", null));
    }

    private RecommandationService service() {
        return new RecommandationService(analysisClient, sujetRepository, new AccesApprenant());
    }

    private static void connecter(String role, Long utilisateurId) {
        Jwt jeton = Jwt.withTokenValue("jeton").header("alg", "none")
                .subject("utilisateur").claim("utilisateurId", utilisateurId).build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jeton, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private static SujetOral sujet(Langue langue, TypeErreur cible) {
        SujetOral s = new SujetOral();
        s.setLangue(langue);
        s.setCompetencesCiblees(Set.of(cible));
        return s;
    }
}
