package tn.esprit.spring.contentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.spring.contentservice.entity.ProfilErreurs;
import tn.esprit.spring.contentservice.entity.enums.Langue;
import tn.esprit.spring.contentservice.entity.enums.TypeErreur;

import java.util.List;
import java.util.Optional;

public interface ProfilErreursRepository extends JpaRepository<ProfilErreurs, Long> {

    List<ProfilErreurs> findByApprenantIdOrderByOccurrencesDesc(String apprenantId);

    Optional<ProfilErreurs> findByApprenantIdAndLangueAndTypeErreur(String apprenantId, Langue langue, TypeErreur typeErreur);
}
