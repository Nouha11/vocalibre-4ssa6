package tn.esprit.spring.contentservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.esprit.spring.contentservice.config.SecurityConfig;
import tn.esprit.spring.contentservice.entity.SujetOral;
import tn.esprit.spring.contentservice.service.SujetOralService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 401 = pas de jeton (qui es-tu ?) ; 403 = jeton valide mais mauvais role (as-tu le droit ?). */
@WebMvcTest(controllers = SujetOralController.class, properties = "spring.cloud.config.enabled=false")
@Import(SecurityConfig.class)
class SujetSecurityTest {

    private static final String SUJET = """
            {"intitule": "Parlez de votre ville.", "langue": "FR", "niveau": "B1", "typeTache": "MONOLOGUE"}""";

    @Autowired MockMvc mvc;
    @MockitoBean SujetOralService service;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void sansJeton_401() throws Exception {
        mvc.perform(get("/api/sujets")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void apprenantConsulteLesSujets_200() throws Exception {
        mvc.perform(get("/api/sujets").with(role("APPRENANT"))).andExpect(status().isOk());
    }

    @Test
    void apprenantNePeutNiCreerNiSupprimer_403() throws Exception {
        mvc.perform(post("/api/sujets").with(role("APPRENANT"))
                .contentType(MediaType.APPLICATION_JSON).content(SUJET)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/sujets/1").with(role("APPRENANT"))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void formateurCreeUnSujet_201AvecSonAdresse() throws Exception {
        SujetOral cree = new SujetOral();
        cree.setId(100L);
        when(service.creer(any())).thenReturn(cree);
        mvc.perform(post("/api/sujets").with(role("FORMATEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content(SUJET))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/sujets/100"));
    }

    @Test
    void sujetSansIntitule_400() throws Exception {
        mvc.perform(post("/api/sujets").with(role("FORMATEUR"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"langue\": \"FR\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    private RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
