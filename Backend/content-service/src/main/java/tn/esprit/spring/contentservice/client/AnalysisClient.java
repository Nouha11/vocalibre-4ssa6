package tn.esprit.spring.contentservice.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import tn.esprit.spring.contentservice.dto.ErreurDto;

// Appel synchrone content -> analysis (via Eureka).
// Si analysis est arrete, lent ou repond une erreur : Resilience4j appelle AnalysisClientFallback.
@FeignClient(name = "analysis-service", fallback = AnalysisClientFallback.class)
public interface AnalysisClient {

    @GetMapping("/api/analyses/apprenants/{apprenantId}/erreurs")
    List<ErreurDto> erreursApprenant(@PathVariable("apprenantId") String apprenantId);
}
