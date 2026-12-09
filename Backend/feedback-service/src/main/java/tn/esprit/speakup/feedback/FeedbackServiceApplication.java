package tn.esprit.speakup.feedback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * MS1 - feedback-service : le formateur corrige un enregistrement de l'apprenant
 * (notes par critere + commentaire). L'enregistrement appartient a recording-service :
 * il est recupere par OpenFeign, par son nom Eureka.
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients // active les clients Feign
public class FeedbackServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FeedbackServiceApplication.class, args);
    }
}
