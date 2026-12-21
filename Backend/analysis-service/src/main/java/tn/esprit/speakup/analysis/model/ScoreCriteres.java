package tn.esprit.speakup.analysis.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Scores sur 0-100 par critere (imbrique, composition 1-1). */
@Data @NoArgsConstructor @AllArgsConstructor
public class ScoreCriteres {
    private int prononciation;
    private int fluidite;
    private int intonation;
    private int lexique;
    private int grammaire;
    private int coherence;
}
