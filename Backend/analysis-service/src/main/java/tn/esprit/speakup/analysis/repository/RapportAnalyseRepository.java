package tn.esprit.speakup.analysis.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import tn.esprit.speakup.analysis.model.RapportAnalyse;

public interface RapportAnalyseRepository extends MongoRepository<RapportAnalyse, String> {
    Optional<RapportAnalyse> findByEnregistrementId(Long enregistrementId);
    boolean existsByEnregistrementId(Long enregistrementId);
    List<RapportAnalyse> findByApprenantIdOrderByDateAnalyseDesc(String apprenantId);
}
