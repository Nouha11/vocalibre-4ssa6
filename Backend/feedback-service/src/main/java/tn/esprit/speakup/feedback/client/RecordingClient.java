package tn.esprit.speakup.feedback.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.speakup.feedback.dto.EnregistrementDto;

// name = nom du service dans Eureka (spring.application.name de recording-service) : aucune URL en dur
@FeignClient(name = "recording-service")
public interface RecordingClient {

    // chemin exact du controleur de recording-service (EnregistrementController)
    @GetMapping("/api/enregistrements/{id}")
    EnregistrementDto findById(@PathVariable("id") Long id);
}
