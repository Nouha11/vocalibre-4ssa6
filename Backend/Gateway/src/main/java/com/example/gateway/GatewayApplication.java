package com.example.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Partie 3 - Methode 1 : une route dynamique (lb:// = via Eureka) par microservice
                .route("feedback-service", r -> r.path("/api/corrections/**")
                        .uri("lb://feedback-service"))
                .route("content-service", r -> r.path("/api/parcours/**", "/api/sujets/**", "/api/recommandations/**")
                        .uri("lb://content-service"))
                .route("recording-service", r -> r.path("/api/enregistrements/**", "/api/consentements/**", "/api/outbox/**")
                        .uri("lb://recording-service"))
                .route("exam-service", r -> r.path("/api/sessions/**")
                        .uri("lb://exam-service"))
                .route("certification-service", r -> r.path("/api/attestations/**", "/api/niveaux/**", "/api/regles/**")
                        .uri("lb://certification-service"))
                .route("objectif-service", r -> r.path("/api/objectifs/**")
                        .uri("lb://objectif-service"))
                .route("analysis-service", r -> r.path("/api/analyses/**")
                        .uri("lb://analysis-service"))

                // Partie 4 : la doc OpenAPI de chaque microservice, exposee pour le Swagger unifie
                .route("feedback-service-docs", r -> r.path("/feedback-service/v3/api-docs")
                        .filters(f -> f.rewritePath("/feedback-service/(?<path>.*)", "/${path}"))
                        .uri("lb://feedback-service"))
                .route("content-service-docs", r -> r.path("/content-service/v3/api-docs")
                        .filters(f -> f.rewritePath("/content-service/(?<path>.*)", "/${path}"))
                        .uri("lb://content-service"))
                .route("recording-service-docs", r -> r.path("/recording-service/v3/api-docs")
                        .filters(f -> f.rewritePath("/recording-service/(?<path>.*)", "/${path}"))
                        .uri("lb://recording-service"))
                .route("exam-service-docs", r -> r.path("/exam-service/v3/api-docs")
                        .filters(f -> f.rewritePath("/exam-service/(?<path>.*)", "/${path}"))
                        .uri("lb://exam-service"))
                // certification-service publie sa doc sur /api-docs (springdoc.api-docs.path)
                .route("certification-service-docs", r -> r.path("/certification-service/v3/api-docs")
                        .filters(f -> f.rewritePath("/certification-service/v3/api-docs", "/api-docs"))
                        .uri("lb://certification-service"))
                .route("objectif-service-docs", r -> r.path("/objectif-service/v3/api-docs")
                        .filters(f -> f.rewritePath("/objectif-service/(?<path>.*)", "/${path}"))
                        .uri("lb://objectif-service"))
                .build();
    }
}
