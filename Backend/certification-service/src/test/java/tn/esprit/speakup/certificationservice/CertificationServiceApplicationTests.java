package tn.esprit.speakup.certificationservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import tn.esprit.speakup.certificationservice.entities.Attestation;
import tn.esprit.speakup.certificationservice.enums.*;
import tn.esprit.speakup.certificationservice.repositories.AttestationRepository;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.rabbitmq.listener.simple.auto-startup=false"})
class CertificationServiceApplicationTests {

    @Test
    void unicitePuisReemission(@Autowired AttestationRepository repo) {
        var premiere = repo.saveAndFlush(creer("A"));
        assertThatThrownBy(() -> repo.saveAndFlush(creer("B")))
                .isInstanceOf(DataIntegrityViolationException.class);
        premiere.setStatut(StatutAttestation.REVOQUEE);
        repo.saveAndFlush(premiere);
        repo.saveAndFlush(creer("C"));
    }

    private Attestation creer(String numero) {
        return Attestation.builder().numero(numero).codeVerification(numero)
                .apprenantId("test-unique").langue(Langue.FR).niveauAtteint(NiveauCECRL.B2)
                .statut(StatutAttestation.EMISE).build();
    }

}
