package tn.esprit.speakup.certificationservice.exceptions;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tn.esprit.speakup.certificationservice.controllers.AttestationController;
import tn.esprit.speakup.certificationservice.services.ICertificationService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    @Test
    void emettreAttestation_examIndisponible_retourne503() throws Exception {
        ICertificationService service = mock(ICertificationService.class);
        when(service.emettreAttestation(any()))
                .thenThrow(new ServiceIndisponibleException("exam-service indisponible"));

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new AttestationController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/api/attestations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apprenantId\":\"sarra\",\"langue\":\"FR\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void emettreAttestation_nonEligible_retourne422() throws Exception {
        ICertificationService service = mock(ICertificationService.class);
        when(service.emettreAttestation(any()))
                .thenThrow(new IllegalStateException("Éligibilité non atteinte"));

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new AttestationController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(post("/api/attestations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apprenantId\":\"sarra\",\"langue\":\"FR\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }
}
