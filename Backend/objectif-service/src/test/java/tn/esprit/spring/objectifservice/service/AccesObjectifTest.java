package tn.esprit.spring.objectifservice.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Un apprenant n'accede qu'a ses objectifs ; FORMATEUR et ADMIN accedent a tous. */
class AccesObjectifTest {

    private final AccesObjectif acces = new AccesObjectif();

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void apprenant_accedeASesObjectifs() {
        connecter("ahmed.bensalah", "ROLE_APPRENANT");
        assertThatCode(() -> acces.verifier("ahmed.bensalah")).doesNotThrowAnyException();
    }

    @Test
    void apprenant_refusePourUnAutre() {
        connecter("ahmed.bensalah", "ROLE_APPRENANT");
        assertThatThrownBy(() -> acces.verifier("yasmine.trabelsi")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> acces.filtrer("yasmine.trabelsi")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void apprenant_listeLimiteeALuiMeme() {
        connecter("ahmed.bensalah", "ROLE_APPRENANT");
        assertThat(acces.filtrer(null)).isEqualTo("ahmed.bensalah");
    }

    @Test
    void formateurEtAdmin_voientTout() {
        for (String role : new String[]{"ROLE_FORMATEUR", "ROLE_ADMIN"}) {
            connecter("leila.mansour", role);
            assertThat(acces.filtrer(null)).isNull();
            assertThat(acces.filtrer("ahmed.bensalah")).isEqualTo("ahmed.bensalah");
            assertThatCode(() -> acces.verifier("ahmed.bensalah")).doesNotThrowAnyException();
        }
    }

    private void connecter(String nom, String role) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(nom, null, role));
    }
}
