package tn.esprit.speakup.feedback.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.speakup.feedback.entity.Correction;

public interface CorrectionRepository extends JpaRepository<Correction, Long> {

    boolean existsByEnregistrementIdAndFormateurId(Long enregistrementId, String formateurId);
}
