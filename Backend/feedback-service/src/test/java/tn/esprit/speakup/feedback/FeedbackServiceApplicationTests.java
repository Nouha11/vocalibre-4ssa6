package tn.esprit.speakup.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:feedback_test"
})
class FeedbackServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
