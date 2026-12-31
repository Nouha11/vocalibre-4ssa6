package tn.esprit.speakup.feedback.service;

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
import tn.esprit.speakup.feedback.client.RecordingClient;
import tn.esprit.speakup.feedback.dto.CorrectionRequest;
import tn.esprit.speakup.feedback.dto.CorrectionUpdateRequest;
import tn.esprit.speakup.feedback.dto.EnregistrementDto;
import tn.esprit.speakup.feedback.entity.Correction;
import tn.esprit.speakup.feedback.producer.CorrectionProducer;
import tn.esprit.speakup.feedback.repository.CorrectionRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Regle 5 : un formateur corrige une seule langue. L'enregistrement 1 est en anglais. */
@ExtendWith(MockitoExtension.class)
class CorrectionLangueTest {

    @Mock CorrectionRepository repository;
    @Mock RecordingClient recordingClient;
    @Mock CorrectionProducer producer;

    private final CorrectionRequest corps =
            new CorrectionRequest(1L, 14., 13., 12., 15., 14., 16., "Good", null, null);

    private CorrectionService service(String role, String langue) {
        Jwt.Builder jwt = Jwt.withTokenValue("x").header("alg", "none").subject("quelqu-un");
        if (langue != null) {
            jwt.claim("langue", langue);
        }
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt.build(), List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        when(recordingClient.findById(1L)).thenReturn(
                new EnregistrementDto(1L, 1L, 10L, "EN", "a.wav", "/audio/a.wav", 60, "ANALYZED", null));
        return new CorrectionService(repository, recordingClient, producer, new LangueFormateur());
    }

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void formateurAnglaisEtAdminPeuventCorriger() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        service("FORMATEUR", "EN").creer(corps, "karim.jaziri");
        service("ADMIN", null).creer(corps, "admin.vocalibre");
        verify(repository, times(2)).save(any());
    }

    @Test
    void formateurFrancaisOuSansLangueRefuse() {
        CorrectionService francais = service("FORMATEUR", "FR");
        assertThrows(AccessDeniedException.class, () -> francais.creer(corps, "leila.mansour"));
        CorrectionService sansLangue = service("FORMATEUR", null);
        assertThrows(AccessDeniedException.class, () -> sansLangue.creer(corps, "x"));
        verify(repository, never()).save(any());
    }

    @Test
    void formateurFrancaisNeModifiePasEtNeSupprimePas() {
        CorrectionService francais = service("FORMATEUR", "FR");
        when(repository.findById(3L)).thenReturn(Optional.of(Correction.builder().id(3L).enregistrementId(1L).build()));
        CorrectionUpdateRequest vide = new CorrectionUpdateRequest(null, null, null, null, null, null, null, null, null);
        assertThrows(AccessDeniedException.class, () -> francais.modifier(3L, vide));
        assertThrows(AccessDeniedException.class, () -> francais.supprimer(3L));
        verify(repository, never()).saveAndFlush(any());
        verify(repository, never()).delete(any());
    }
}
