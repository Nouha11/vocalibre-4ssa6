package tn.esprit.speakup.exam.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import tn.esprit.speakup.exam.config.SecurityConfig;
import tn.esprit.speakup.exam.service.NoteService;
import tn.esprit.speakup.exam.service.SessionService;

// 401 = pas de jeton (qui es-tu ?) ; 403 = jeton valide mais mauvais rôle (as-tu le droit ?)
@WebMvcTest(SessionController.class)
@Import(SecurityConfig.class)
class SessionSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean SessionService sessionService;
    @MockitoBean NoteService noteService;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void sansJeton_401() throws Exception {
        mvc.perform(get("/api/sessions/1")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/sessions/1/note")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/sessions/1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(sessionService, noteService);
    }

    @Test
    void apprenantConsulteUneSession_200() throws Exception {
        mvc.perform(get("/api/sessions/1").with(role("APPRENANT"))).andExpect(status().isOk());
    }

    @Test
    void apprenantNePeutPasValiderSaNote_403() throws Exception {
        mvc.perform(put("/api/sessions/1/note").with(role("APPRENANT"))).andExpect(status().isForbidden());
        verifyNoInteractions(noteService);
    }

    @Test
    void formateurValideUneNote_200() throws Exception {
        mvc.perform(put("/api/sessions/1/note").with(role("FORMATEUR"))).andExpect(status().isOk());
        verify(noteService).validerNote(1L);
    }

    @Test
    void formateurNePeutPasSupprimer_403() throws Exception {
        mvc.perform(delete("/api/sessions/1").with(role("FORMATEUR"))).andExpect(status().isForbidden());
        verifyNoInteractions(sessionService);
    }

    @Test
    void adminSupprime_204() throws Exception {
        mvc.perform(delete("/api/sessions/1").with(role("ADMIN"))).andExpect(status().isNoContent());
        verify(sessionService).supprimer(1L);
    }

    private RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
