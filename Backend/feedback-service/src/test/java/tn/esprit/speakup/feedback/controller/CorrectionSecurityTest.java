package tn.esprit.speakup.feedback.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.speakup.feedback.config.SecurityConfig;
import tn.esprit.speakup.feedback.service.CorrectionService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 401 sans jeton, 403 avec un mauvais role, 201 avec le role FORMATEUR. */
@WebMvcTest(CorrectionController.class)
@Import(SecurityConfig.class)
class CorrectionSecurityTest {

    private static final String CORPS = """
            {"enregistrementId":1,"prononciation":14,"fluidite":13,"intonation":12,
             "lexique":15,"grammaire":14,"coherence":16,"commentaireGeneral":"Bien"}""";

    @Autowired MockMvc mvc;
    @MockitoBean CorrectionService service;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void sansJeton_401() throws Exception {
        mvc.perform(get("/api/corrections")).andExpect(status().isUnauthorized());
    }

    @Test
    void apprenantNePeutPasCorriger_403() throws Exception {
        mvc.perform(post("/api/corrections").contentType(MediaType.APPLICATION_JSON).content(CORPS)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENANT"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void formateurCorrige_201_etSonIdentifiantVientDuJeton() throws Exception {
        mvc.perform(post("/api/corrections").contentType(MediaType.APPLICATION_JSON).content(CORPS)
                        .with(jwt().jwt(j -> j.subject("leila.mansour"))
                                .authorities(new SimpleGrantedAuthority("ROLE_FORMATEUR"))))
                .andExpect(status().isCreated());
        verify(service).creer(any(), eq("leila.mansour"));
    }
}
