package tn.esprit.speakup.exam.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.speakup.exam.model.EtapeSession;

public interface EtapeSessionRepository extends JpaRepository<EtapeSession, Long> {
    Optional<EtapeSession> findByEnregistrementId(Long enregistrementId);
}
