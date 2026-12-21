package tn.esprit.speakup.analysis.client;

import lombok.Data;
import java.util.List;
import java.util.Set;

@Data
public class SujetDTO {
    private Long id;
    private String intitule;
    private String theme;
    private String langue;
    private String niveau;
    private String typeTache;
    private List<String> relances;
    private Set<String> competencesCiblees;
}