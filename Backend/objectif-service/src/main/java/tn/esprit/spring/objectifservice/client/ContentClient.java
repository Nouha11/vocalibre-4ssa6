package tn.esprit.spring.objectifservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.spring.objectifservice.dto.ParcoursDto;

import java.util.List;

// name = nom du service dans Eureka : aucune URL en dur
@FeignClient(name = "content-service")
public interface ContentClient {

    // ParcoursController de content-service : parcours filtres par langue et niveau
    @GetMapping("/api/parcours")
    List<ParcoursDto> findParcours(@RequestParam("langue") String langue,
                                   @RequestParam("niveau") String niveau);

    @GetMapping("/api/parcours/{id}")
    ParcoursDto findParcoursById(@PathVariable("id") Long id);
}
