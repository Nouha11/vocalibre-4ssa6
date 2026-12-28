package tn.esprit.speakup.exam.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Analyse reçue dans analysis.completed. On la garde, car elle peut arriver
 * avant que l'enregistrement soit associé à une étape de la session.
 */
@Entity
@Table(name = "analyses_recues")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AnalyseRecue {

    @Id
    private Long enregistrementId;

    private String analyseId;
    private double prononciation;
    private double fluidite;
    private double intonation;
    private double lexique;
    private double grammaire;
    private double coherence;
}
