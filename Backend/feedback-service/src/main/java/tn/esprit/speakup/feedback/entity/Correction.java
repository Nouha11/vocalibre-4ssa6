package tn.esprit.speakup.feedback.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.speakup.feedback.entity.enums.StatutCorrection;

import java.time.LocalDate;

/**
 * Correction d'un enregistrement par un formateur.
 * enregistrementId reference un enregistrement de RECORDING-SERVICE : simple identifiant,
 * pas de @ManyToOne (l'objet appartient a un autre microservice et a une autre base).
 */
@Entity
@Table(name = "correction",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_correction_enregistrement_formateur",
                columnNames = {"enregistrementId", "formateurId"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Correction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant d'un enregistrement de RECORDING-SERVICE. */
    @Column(nullable = false)
    private Long enregistrementId;

    /** Identifiant du formateur (claim "sub" du JWT Keycloak plus tard). */
    @Column(nullable = false)
    private String formateurId;

    // Notes sur 20, une par critere d'evaluation de l'oral
    @Column(nullable = false) private Double prononciation;
    @Column(nullable = false) private Double fluidite;
    @Column(nullable = false) private Double intonation;
    @Column(nullable = false) private Double lexique;
    @Column(nullable = false) private Double grammaire;
    @Column(nullable = false) private Double coherence;

    /** Moyenne des six criteres, calculee automatiquement. */
    private Double noteGlobale;

    @Column(nullable = false, length = 2000)
    private String commentaireGeneral;

    @Column(nullable = false)
    private LocalDate dateCorrection;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCorrection statut;

    @PrePersist
    @PreUpdate
    void completer() {
        if (dateCorrection == null) {
            dateCorrection = LocalDate.now();
        }
        if (statut == null) {
            statut = StatutCorrection.BROUILLON;
        }
        noteGlobale = Math.round((prononciation + fluidite + intonation
                + lexique + grammaire + coherence) / 6.0 * 100) / 100.0;
    }
}
