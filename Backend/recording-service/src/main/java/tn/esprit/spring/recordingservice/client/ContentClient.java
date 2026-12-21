package tn.esprit.spring.recordingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "content-service")
public interface ContentClient {

    @GetMapping("/api/sujets/{id}")
    SujetDTO obtenirSujet(@PathVariable("id") Long id);
}
