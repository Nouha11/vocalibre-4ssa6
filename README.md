# Vocalibre – Entraînement et évaluation de l'expression orale (FR / EN)

Mini-projet AWD (MT-41) – 2026-2027 – ESPRIT – Classe 4 SSA 6 – Enseignante : Rim Doussi

## 1. Sujet
Application web distribuée qui fait parler l'apprenant, analyse sa prise de parole par IA (transcription, prononciation,
fluidité, intonation, lexique, grammaire, cohérence) et le prépare aux certifications CECRL (B1 → C2) en français et en anglais.
Le formateur suit ses groupes, réécoute les enregistrements et ajuste les notes.

L'identité (identifiant, mot de passe, email, rôles) est gérée par **Keycloak**. Les services ne stockent que les données métier
et référencent chaque personne par son `keycloakId` (claim `sub` du JWT).

## 2. Équipe
| Membre | GitHub | Microservice | Base | Lot commun |
|---|---|---|---|---|
| Oumeyma Radhouani | [@oumeyma-radhouani](https://github.com/oumeyma-radhouani) | MS1 `feedback-service` (correction des enregistrements par le formateur) | H2 | Keycloak + sécurité Gateway |
| Mehdi Sghaier | [@mehdi-sg](https://github.com/mehdi-sg) | MS2 `content-service` | H2 | Eureka, Config Server, docker-compose |
| Mohammed Tayssir Lamouri | [@tayssir20](https://github.com/tayssir20) | MS3 `recording-service` | MySQL | MS commun : pipeline audio (STT) |
| Sarra Jemai | [@jemaisarah](https://github.com/jemaisarah) | MS4 `exam-service` | MySQL | MS commun : scoring et feedback |
| Nourchene Khemiri | [@Nourchenekhemiri](https://github.com/Nourchenekhemiri) | MS5 `certification-service` | H2 | Frontend apprenant |
| Nouha Hamrouni | [@Nouha11](https://github.com/Nouha11) | MS6 `objectif-service` (objectifs de certification de l'apprenant) | MySQL | Frontend formateur / admin |
| Groupe | | `analysis-service` (microservice commun) | MongoDB | |

## 3. Architecture
Diagramme global : `Documentation/Diagrams/Global/architecture_globale.png` (un dossier par microservice dans `Documentation/Diagrams/`).

- **Infrastructure :** Angular, API Gateway (Spring Cloud Gateway), Eureka, Config Server, Keycloak, RabbitMQ, MinIO, Docker Compose.
- **Stack :** Java 17, Spring Boot 4.1, Spring Data JPA, springdoc-openapi, Maven. IA : Whisper, LanguageTool.
- **Synchrone (OpenFeign, appel par le nom Eureka) :** `feedback`→`recording`, `recording`→`content`, `exam`→`content`, `exam`→`feedback`, `certification`→`exam`, `objectif`→`certification`, `objectif`→`content`, `content`→`analysis` (détail : `Documentation/Appels_Synchrones.txt`).
- **Asynchrone (RabbitMQ) :** `audio.received` (recording→analysis), `analysis.completed` (analysis→recording, content, exam), `correction.validee` (feedback→exam), `exam.graded` (exam→certification), `level.estimated` (certification→objectif), chacun avec un `eventId` pour l'idempotence (détail : `Documentation/Appels_Asynchrones.txt`).

## 4. Structure du dépôt
```
Backend/          un projet par microservice + Eureka (8761), Gateway (8089), admin-server (8088), config-server (à venir)
Frontend/         application Angular
Documentation/    Dossier_Technique_SpeakUp.docx · Appels_Synchrones.txt · Appels_Asynchrones.txt
                  Diagrams/ (Global/ + un dossier par microservice) · Postman/ · Presentation/
```

## 5. Lancement

### Pré-requis
- Java 17, Maven 3.9+ (Gradle via `gradlew` pour content-service et objectif-service)
- RabbitMQ (5672) pour les événements asynchrones, MySQL pour recording, exam et objectif, MongoDB pour analysis
- Node.js 18+ et Angular CLI (pour `Frontend/`)
- Docker et Docker Compose
- Un realm Keycloak exporté (`keycloak/realm-export.json`, à versionner par le responsable Keycloak/Gateway)

### En local, service par service (développement)
```bash
# Infrastructure d'abord
cd Backend/Eureka        && mvn spring-boot:run   # 8761
cd Backend/Gateway       && mvn spring-boot:run   # 8089
cd Backend/admin-server  && mvn spring-boot:run   # 8088 (Spring Boot Admin)

# Puis chaque microservice
cd Backend/feedback-service && mvn spring-boot:run   # projets Maven
cd Backend/content-service  && ./gradlew bootRun     # projets Gradle (content, objectif)
```
Chaque service expose sa documentation Swagger sur `http://localhost:<port>/swagger-ui.html`
et sa console H2 (si H2) sur `/h2-console`.

### Avec Docker Compose (démo complète)
```bash
docker compose up --build
```
`docker-compose.yml` démarre dans l'ordre : Keycloak, Config Server, Eureka, RabbitMQ, MinIO,
puis l'API Gateway, les 7 microservices et le frontend Angular.

*(Section à affiner une fois `docker-compose.yml` finalisé par le binôme Config/Eureka/Compose — S9 du planning.)*

## 6. Gestion de projet et Git
- Kanban : GitHub Projects — *lien à ajouter par le responsable de la gestion de projet dès sa création (voir §9/§10 du dossier technique)*
- Branches `main` (protégée) / `develop` / `feature/<service>-<fonctionnalité>` ; fusion par Pull Request relue par un autre membre.
- Commits : Conventional Commits (`feat`, `fix`, `docs`, `chore`), chacun depuis son propre compte.

## 7. Données et licences
Aucun apprenant réel n'est enregistré. Sources : Mozilla Common Voice (CC0), speechocean762 (CC BY 4.0),
Multilingual LibriSpeech (CC BY 4.0), voix synthétiques Piper, données générées (Faker, graine fixe) et enregistrements
consentis de l'équipe. Citer les auteurs des corpus CC BY ; ne pas reproduire les sujets officiels.
