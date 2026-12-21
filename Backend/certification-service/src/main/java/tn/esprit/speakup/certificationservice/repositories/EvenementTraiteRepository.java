package tn.esprit.speakup.certificationservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.speakup.certificationservice.entities.EvenementTraite;

@Repository
public interface EvenementTraiteRepository extends JpaRepository<EvenementTraite, String> {
}
