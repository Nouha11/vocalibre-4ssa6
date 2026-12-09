package tn.esprit.speakup.analysis.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "content-service", fallback = ContentClientFallback.class)
public interface ContentClient {

    @GetMapping("/api/sujets/{id}")
    SujetDTO getSujet(@PathVariable("id") Long id);
}