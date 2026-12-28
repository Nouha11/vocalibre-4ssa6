package tn.esprit.speakup.exam.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.speakup.exam.model.SessionExamen;

public interface SessionExamenRepository extends JpaRepository<SessionExamen, Long> {
    List<SessionExamen> findByApprenantId(String apprenantId);

    // Verrou : deux étapes de la même session ne sont pas notées en même temps
    @Query(value = "select id from sessions_examen where id = :id for update", nativeQuery = true)
    Long verrouiller(@Param("id") Long id);
}
