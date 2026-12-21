package tn.esprit.speakup.analysis.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Imbrique dans RapportAnalyse (composition 1-N). type = un TypeErreur (GRAMMAIRE, LEXIQUE...). */
@Data @NoArgsConstructor @AllArgsConstructor
public class ErreurLinguistique {
    private String type;
    private String extrait;
    private String correction;
    private String regle;
}
