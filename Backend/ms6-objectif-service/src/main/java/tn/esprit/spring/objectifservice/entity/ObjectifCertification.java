package tn.esprit.spring.objectifservice.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.spring.objectifservice.entity.enums.Certification;
import tn.esprit.spring.objectifservice.entity.enums.Langue;
import tn.esprit.spring.objectifservice.entity.enums.NiveauCECRL;
import tn.esprit.spring.objectifservice.entity.enums.StatutObjectif;

import java.time.LocalDate;

/**
 * Objectif de certification d'un apprenant.
 * parcoursId reference un parcours de CONTENT-SERVICE : simple identifiant, pas de @ManyToOne.
 * noteMinimaleRequise et nbSessionsMinRequis sont copies de la regle de CERTIFICATION-SERVICE
 * au moment de la creation.
 */
@Entity
@Table(name = "objectif_certification")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ObjectifCertification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String apprenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Certification certification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private Langue langue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private NiveauCECRL niveauCible;

    @Column(nullable = false)
    private LocalDate dateExamen;

    /** Identifiant d'un parcours de CONTENT-SERVICE. */
    @Column(nullable = false)
    private Long parcoursId;

    /** Copie de la regle de validation du niveau vise (CERTIFICATION-SERVICE). */
    private Double noteMinimaleRequise;
    private Integer nbSessionsMinRequis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutObjectif statut;

    @Column(nullable = false, updatable = false)
    private LocalDate dateCreation;

    @PrePersist
    void completer() {
        if (dateCreation == null) {
            dateCreation = LocalDate.now();
        }
        if (statut == null) {
            statut = StatutObjectif.EN_COURS;
        }
    }
}
