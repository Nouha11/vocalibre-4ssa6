package tn.esprit.speakup.exam.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.speakup.exam.model.SessionExamen;

public interface SessionExamenRepository extends JpaRepository<SessionExamen, Long> {
}