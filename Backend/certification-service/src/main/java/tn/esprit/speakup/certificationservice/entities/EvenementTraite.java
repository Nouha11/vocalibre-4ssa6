package tn.esprit.speakup.certificationservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Table technique d'idempotence : un événement RabbitMQ dont l'eventId est déjà enregistré est ignoré.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EvenementTraite {

    @Id
    @Column(length = 64)
    private String eventId;

    @Column(length = 40)
    private String type;

    private LocalDateTime dateTraitement;
}
