package tn.esprit.speakup.analysis.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Imbrique dans RapportAnalyse (composition 1-N). */
@Data @NoArgsConstructor @AllArgsConstructor
public class ConseilFeedback {
    private String texte;
}
