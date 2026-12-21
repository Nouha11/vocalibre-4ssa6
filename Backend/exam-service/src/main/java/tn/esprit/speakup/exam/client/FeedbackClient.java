package tn.esprit.speakup.exam.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import tn.esprit.speakup.exam.dto.CorrectionDto;

@FeignClient(name = "feedback-service")
public interface FeedbackClient {

    // CorrectionController : renvoie une liste (vide ou 1 élément : une correction par enregistrement)
    @GetMapping("/api/corrections")
    List<CorrectionDto> correctionsParEnregistrement(@RequestParam("enregistrementId") Long enregistrementId);
}
