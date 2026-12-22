# Vocalibre – Entraînement et évaluation de l'expression orale (FR / EN)

Mini-projet AWD (MT-41) – 2026-2027 – ESPRIT – Classe 4 SSA 6 – Enseignante : Rim Doussi

## 1. Sujet
Application web distribuée qui fait parler l'apprenant, analyse sa prise de parole par IA (transcription, prononciation,
fluidité, intonation, lexique, grammaire, cohérence) et le prépare aux certifications CECRL (B1 → C2) en français et en anglais.
Le formateur suit ses groupes, réécoute les enregistrements et ajuste les notes.

L'identité (identifiant, mot de passe, email, rôles) sera gérée par **Keycloak**. Les services ne stockent que les données métier
et référencent chaque personne par son `keycloakId` (claim `sub` du JWT).

## 2. Équipe et microservices
| Membre | Microservice | Rôle | Port | Base |
|---|---|---|---|---|
| Oumeyma Radhouani ([@oumeyma-radhouani](https://github.com/oumeyma-radhouani)) | MS1 `feedback-service` | Correction des enregistrements par le formateur | 8081 | H2 |
| Mehdi Sghaier ([@mehdi-sg](https://github.com/mehdi-sg)) | MS2 `content-service` | Parcours, sujets oraux et recommandations | 8082 | H2 |
| Mohammed Tayssir Lamouri ([@tayssir20](https://github.com/tayssir20)) | MS3 `recording-service` | Enregistrements audio et consentements | 8085 | MySQL |
| Sarra Jemai ([@jemaisarah](https://github.com/jemaisarah)) | MS4 `exam-service` | Épreuves blanches et notes | 8084 | MySQL |
| Nourchene Khemiri ([@Nourchenekhemiri](https://github.com/Nourchenekhemiri)) | MS5 `certification-service` | Niveau estimé, règles de validation et attestations | 8087 | H2 |
| Nouha Hamrouni ([@Nouha11](https://github.com/Nouha11)) | MS6 `objectif-service` | Objectifs de certification de l'apprenant | 8086 | MySQL |
| Groupe | MS7 `analysis-service` | Analyse des enregistrements : transcription, scores, erreurs récurrentes | 8083 | MongoDB |

**Tâches communes (prévues), en plus du microservice de chacun :**

| Tâche | Responsable |
|---|---|
| Keycloak et sécurité de la Gateway | Oumeyma |
| Eureka, Config Server, Docker Compose | Mehdi |
| `analysis-service` : pipeline audio (STT) | Tayssir |
| `analysis-service` : scoring et feedback | Sarra |
| Frontend apprenant | Nourchene |
| Frontend formateur / admin | Nouha |

## 3. Architecture
Diagramme global : `Documentation/Diagrams/Global/architecture_globale.png` (un dossier par microservice dans `Documentation/Diagrams/`).

### Infrastructure
| Composant | Port | Rôle |
|---|---|---|
| `Eureka` | 8761 | Annuaire des services |
| `Gateway` | 8089 | Point d'entrée unique (Spring Cloud Gateway) et Swagger centralisé |
| `admin-server` | 8088 | Supervision des services (Spring Boot Admin + Actuator) |
| RabbitMQ | 5672 | Événements asynchrones |

**Stack :** Java 17, Spring Boot 4.1, Spring Cloud 2025.1, Spring Data JPA / MongoDB, OpenFeign, RabbitMQ, springdoc-openapi, Maven et Gradle.

### Routes de la Gateway (`http://localhost:8089`)
| Microservice | Routes |
|---|---|
| `feedback-service` | `/api/corrections` |
| `content-service` | `/api/parcours`, `/api/sujets`, `/api/recommandations` |
| `recording-service` | `/api/enregistrements`, `/api/consentements`, `/api/outbox` |
| `exam-service` | `/api/sessions` |
| `certification-service` | `/api/attestations`, `/api/niveaux`, `/api/regles` |
| `objectif-service` | `/api/objectifs` |
| `analysis-service` | `/api/analyses` |

### Appels synchrones (OpenFeign, par le nom Eureka)
| Appelant | Appelé |
|---|---|
| `feedback-service` | `recording-service` |
| `recording-service` | `content-service` |
| `exam-service` | `content-service`, `feedback-service` |
| `certification-service` | `exam-service` |
| `objectif-service` | `certification-service`, `content-service` |
| `content-service` | `analysis-service` |

Détail : `Documentation/Appels_Synchrones.txt`.

### Événements asynchrones (RabbitMQ)
| Événement | Producteur | Consommateurs |
|---|---|---|
| `audio.received` | `recording-service` | `analysis-service` |
| `analysis.completed` | `analysis-service` | `recording-service`, `content-service`, `exam-service` |
| `correction.validee` | `feedback-service` | `exam-service` |
| `exam.graded` | `exam-service` | `certification-service` |
| `level.estimated` | `certification-service` | `objectif-service` |

Détail (queues et champs des messages) : `Documentation/Appels_Asynchrones.txt`.

### En cours et à venir
- En cours : intégration RabbitMQ de `recording-service` (`audio.received` et `analysis.completed`).
- `analysis-service` utilise une analyse simulée (pas de vrai moteur de transcription).
- À venir : frontend Angular, Keycloak, Config Server, Docker Compose, stockage MinIO.

## 4. Structure du dépôt
```
Backend/          un projet par microservice + Eureka, Gateway, admin-server, config-server (à venir)
Frontend/         application Angular (à venir)
Documentation/    Dossier_Technique_SpeakUp.docx · Appels_Synchrones.txt · Appels_Asynchrones.txt
                  Diagrams/ (Global/ + un dossier par microservice) · Postman/ · Presentation/
```

## 5. Lancement

### Pré-requis
- Java 17 (Maven et Gradle sont fournis par `mvnw` et `gradlew`)
- RabbitMQ (5672)
- MySQL (3306) pour recording, exam et objectif : bases créées automatiquement (identifiants dans `application.properties`)
- MongoDB (27017) pour analysis

### Démarrage
Démarrer RabbitMQ, MySQL et MongoDB, puis lancer chaque projet dans son propre terminal, depuis la racine du dépôt (Git Bash) :
```bash
# 1. Infrastructure, Eureka en premier
cd Backend/Eureka       && ./mvnw spring-boot:run
cd Backend/Gateway      && ./mvnw spring-boot:run
cd Backend/admin-server && ./mvnw spring-boot:run

# 2. Microservices Maven : feedback, recording, exam, certification, analysis
cd Backend/feedback-service && ./mvnw spring-boot:run

# 3. Microservices Gradle : content, objectif
cd Backend/content-service && ./gradlew bootRun
```

### Adresses utiles
| Outil | Adresse |
|---|---|
| Eureka | `http://localhost:8761` |
| Spring Boot Admin | `http://localhost:8088` |
| Swagger centralisé (MS1 à MS6) | `http://localhost:8089/swagger-ui.html` |
| Console H2 (feedback, content, certification) | `http://localhost:<port>/h2-console` |
| Management RabbitMQ | `http://localhost:15672` |

Collection Postman pour tester les routes de la Gateway : `Documentation/Postman/`.

## 6. Gestion de projet et Git
- Kanban : GitHub Projects — *lien à ajouter par le responsable de la gestion de projet dès sa création (voir §9/§10 du dossier technique)*
- Branches : `main` et une branche `feature/<service>` par microservice, fusionnée par Pull Request.
- Commits : Conventional Commits (`feat`, `fix`, `docs`, `chore`), chacun depuis son propre compte.

## 7. Données et licences
Aucun apprenant réel n'est enregistré. Sources : Mozilla Common Voice (CC0), speechocean762 (CC BY 4.0),
Multilingual LibriSpeech (CC BY 4.0), voix synthétiques Piper, données générées (Faker, graine fixe) et enregistrements
consentis de l'équipe. Citer les auteurs des corpus CC BY ; ne pas reproduire les sujets officiels.
