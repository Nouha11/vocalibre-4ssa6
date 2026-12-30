package tn.esprit.speakup.certificationservice.config;

import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.context.annotation.*;
import tn.esprit.speakup.certificationservice.repositories.*;
import tn.esprit.speakup.certificationservice.enums.StatutAttestation;

@Configuration
public class CertificationMetrics {
    @Bean
    MeterBinder certificationGauges(AttestationRepository attestations, EvenementTraiteRepository events) {
        return registry -> {
            for (var statut : StatutAttestation.values()) {
                registry.gauge("ms5.attestations", java.util.List.of(
                        io.micrometer.core.instrument.Tag.of("statut", statut.name())),
                        attestations, repo -> repo.countByStatut(statut));
            }
            registry.gauge("ms5.evenements.traites", events, EvenementTraiteRepository::count);
        };
    }
}