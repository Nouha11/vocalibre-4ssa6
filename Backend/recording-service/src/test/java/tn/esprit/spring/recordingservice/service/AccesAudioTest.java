package tn.esprit.spring.recordingservice.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.spring.recordingservice.entity.Enregistrement;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AccesAudioTest {

    private final AccesAudio acces = new AccesAudio();
    private final Enregistrement voixFr = Enregistrement.builder().utilisateurId(1L).langue("FR").build();

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    private void connecter(String role, long utilisateurId, String langue) {
        Jwt.Builder jwt = Jwt.withTokenValue("x").header("alg", "none").claim("utilisateurId", utilisateurId);
        if (langue != null) {
            jwt.claim("langue", langue);
        }
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt.build(), List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private void refuse403() {
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> acces.verifier(voixFr)).getStatusCode().value());
    }

    @Test
    void formateurEcouteSeulementSaLangue() {
        connecter("FORMATEUR", 10, "FR");
        assertDoesNotThrow(() -> acces.verifier(voixFr));
        connecter("FORMATEUR", 11, "EN");
        refuse403();
        connecter("FORMATEUR", 12, null);
        refuse403();
    }

    @Test
    void apprenantEcouteSeulementSaVoix() {
        connecter("APPRENANT", 1, null);
        assertDoesNotThrow(() -> acces.verifier(voixFr));
        connecter("APPRENANT", 2, null);
        refuse403();
    }

    @Test
    void adminEcouteTout() {
        connecter("ADMIN", 99, null);
        assertDoesNotThrow(() -> acces.verifier(voixFr));
    }
}
