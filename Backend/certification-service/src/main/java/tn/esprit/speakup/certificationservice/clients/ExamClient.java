package tn.esprit.speakup.certificationservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.speakup.certificationservice.dto.SessionExamenDto;

import java.util.List;

/**
 * Client OpenFeign synchrone vers MS4 (exam-service) via Eureka.
 */
@FeignClient(name = "exam-service")
public interface ExamClient {

    @GetMapping("/api/sessions")
    List<SessionExamenDto> getSessionsByApprenant(@RequestParam("apprenantId") String apprenantId);
}
