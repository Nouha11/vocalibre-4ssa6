package tn.esprit.speakup.exam.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "etapes_session")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EtapeSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int ordre;
    private String questionTexte;
    private Long enregistrementId;

    @Column(unique = true)
    private String analyseId; // Unique pour garantir l'idempotence RabbitMQ

    // Scores reçus dans analysis.completed (null tant que l'analyse n'est pas arrivée)
    private Double prononciation;
    private Double fluidite;
    private Double intonation;
    private Double lexique;
    private Double grammaire;
    private Double coherence;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    private SessionExamen sessionExamen;
}