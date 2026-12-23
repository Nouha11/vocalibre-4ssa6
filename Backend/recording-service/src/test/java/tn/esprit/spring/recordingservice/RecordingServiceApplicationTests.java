package tn.esprit.spring.recordingservice;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Necessite MySQL (recording_db) : desactive pour que le build passe sans base demarree
@Disabled("Necessite MySQL demarre")
@SpringBootTest
class RecordingServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
