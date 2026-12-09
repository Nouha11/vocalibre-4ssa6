package tn.esprit.speakup.exam.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import tn.esprit.speakup.exam.dto.SujetDto;

// name = nom du service dans Eureka (spring.application.name de content-service)
@FeignClient(name = "content-service")
public interface ContentClient {

    // correspond à SujetOralController : GET /api/sujets/aleatoire
    @GetMapping("/api/sujets/aleatoire")
    SujetDto sujetAleatoire(@RequestParam(name = "langue", required = false) String langue,
                            @RequestParam(name = "niveau", required = false) String niveau,
                            @RequestParam(name = "type", required = false) String type);
}