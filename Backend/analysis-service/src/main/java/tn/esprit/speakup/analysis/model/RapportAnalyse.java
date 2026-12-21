package tn.esprit.speakup.analysis.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Document racine MongoDB (dossier technique 7.7) : tout le rapport est lu en une seule requete.
 * enregistrementId / apprenantId : references par identifiant vers recording-service / Keycloak.
 */
@Document(collection = "rapports_analyse")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class RapportAnalyse {

    @Id
    private String id;

    @Indexed(unique = true) // un seul rapport par enregistrement : idempotence de audio.received
    private Long enregistrementId;

    @Indexed
    private String apprenantId;

    private Long sujetId;
    private String langue;              // FR, EN
    private String niveauSujet;         // niveau du sujet recu dans audio.received
    private String niveauEstimeCECRL;   // A2 ... C2
    private LocalDateTime dateAnalyse;
    private long dureeTraitementMs;

    // documents imbriques
    private Transcription transcription;
    private ScoreCriteres scores;
    private List<ErreurLinguistique> erreurs;
    private List<ConseilFeedback> conseils;

    // nombre d'erreurs par type : {"GRAMMAIRE": 3, "LEXIQUE": 1}
    private Map<String, Integer> erreursParType;
}
