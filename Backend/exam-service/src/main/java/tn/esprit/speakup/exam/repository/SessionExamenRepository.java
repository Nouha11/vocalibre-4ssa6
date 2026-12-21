package tn.esprit.speakup.exam.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.speakup.exam.model.SessionExamen;

public interface SessionExamenRepository extends JpaRepository<SessionExamen, Long> {
    List<SessionExamen> findByApprenantId(String apprenantId);
}
