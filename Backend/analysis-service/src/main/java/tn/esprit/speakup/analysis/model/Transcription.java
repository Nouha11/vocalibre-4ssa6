package tn.esprit.speakup.analysis.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Imbrique dans RapportAnalyse (composition 1-1). */
@Data @NoArgsConstructor @AllArgsConstructor
public class Transcription {
    private String texte;
    private String modeleSTT;
    private int debitMotsParMinute;
    private int nbPauses;
}
