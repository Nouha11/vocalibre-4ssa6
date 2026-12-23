package tn.esprit.speakup.exam;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Necessite MySQL (exam_db) : desactive pour que le build passe sans base demarree
@Disabled("Necessite MySQL demarre")
@SpringBootTest
class ExamServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
