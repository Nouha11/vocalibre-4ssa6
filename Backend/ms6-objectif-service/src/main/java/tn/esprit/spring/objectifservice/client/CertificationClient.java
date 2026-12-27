package tn.esprit.spring.objectifservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.spring.objectifservice.dto.RegleDto;

import java.util.List;

// name = nom du service dans Eureka : aucune URL en dur
@FeignClient(name = "certification-service")
public interface CertificationClient {

    // RegleValidationController de certification-service : liste des regles par niveau
    @GetMapping("/api/regles")
    List<RegleDto> findAllRegles();
}
