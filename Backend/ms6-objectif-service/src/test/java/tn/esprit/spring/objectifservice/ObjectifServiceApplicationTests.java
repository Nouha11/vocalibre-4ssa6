package tn.esprit.spring.objectifservice;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Necessite MySQL (objectif_db) : desactive pour que le build passe sans base demarree
@Disabled("Necessite MySQL demarre")
@SpringBootTest(properties = "eureka.client.enabled=false")
class ObjectifServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
