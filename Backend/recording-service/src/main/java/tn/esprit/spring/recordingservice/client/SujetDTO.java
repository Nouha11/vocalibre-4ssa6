
package tn.esprit.spring.recordingservice.client;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;

@Getter
@Setter
public class SujetDTO {

    private Long id;
    private String intitule;
    private String theme;
    private String langue;
    private String niveau;
    private String typeTache;
    private String documentDeclencheur;
    private int dureePreparationSec;
    private int dureeParoleSec;
    private List<String> relances;
    private Set<String> competencesCiblees;
    private String auteurId;
}
