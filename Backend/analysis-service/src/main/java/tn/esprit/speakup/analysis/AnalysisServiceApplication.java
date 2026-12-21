package tn.esprit.speakup.analysis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Plus d'appel synchrone sortant (ContentClient supprime pour eviter le cycle content <-> analysis) :
// les infos du sujet arrivent dans l'evenement audio.received.
@SpringBootApplication
public class AnalysisServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AnalysisServiceApplication.class, args);
	}
}
