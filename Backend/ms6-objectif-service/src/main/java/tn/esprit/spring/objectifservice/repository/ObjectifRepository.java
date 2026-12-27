package tn.esprit.spring.objectifservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.spring.objectifservice.entity.ObjectifCertification;
import tn.esprit.spring.objectifservice.entity.enums.Certification;
import tn.esprit.spring.objectifservice.entity.enums.Langue;
import tn.esprit.spring.objectifservice.entity.enums.StatutObjectif;

import java.util.List;

public interface ObjectifRepository extends JpaRepository<ObjectifCertification, Long> {

    boolean existsByApprenantIdAndCertificationAndStatut(String apprenantId,
                                                         Certification certification,
                                                         StatutObjectif statut);

    List<ObjectifCertification> findByApprenantIdAndLangueAndStatut(String apprenantId,
                                                                    Langue langue,
                                                                    StatutObjectif statut);
}
