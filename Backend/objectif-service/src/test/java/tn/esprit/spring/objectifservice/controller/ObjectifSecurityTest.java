package tn.esprit.spring.objectifservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.spring.objectifservice.config.SecurityConfig;
import tn.esprit.spring.objectifservice.service.ObjectifService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 401 sans jeton, reponse normale avec un jeton valide. */
@WebMvcTest(ObjectifController.class)
@Import(SecurityConfig.class)
class ObjectifSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean ObjectifService service;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void sansJeton_401() throws Exception {
        mvc.perform(get("/api/objectifs")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/objectifs/1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void avecJeton_200() throws Exception {
        mvc.perform(get("/api/objectifs").with(jwt())).andExpect(status().isOk());
    }

    @Test
    void avecJeton_supprimer_204() throws Exception {
        mvc.perform(delete("/api/objectifs/1").with(jwt())).andExpect(status().isNoContent());
    }
}
