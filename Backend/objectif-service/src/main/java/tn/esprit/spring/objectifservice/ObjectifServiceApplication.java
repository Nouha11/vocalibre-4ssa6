package tn.esprit.spring.objectifservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * MS6 - objectif-service : l'apprenant fixe un objectif de certification
 * (ex. DELF B2 le 15/06). Le service verifie la regle de validation du niveau vise
 * aupres de certification-service et rattache un parcours de content-service (OpenFeign).
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients // active les clients Feign
public class ObjectifServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ObjectifServiceApplication.class, args);
    }
}
