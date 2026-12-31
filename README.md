# Vocalibre – Entraînement et évaluation de l'expression orale (FR / EN)

Mini-projet AWD (MT-41) – 2026-2027 – ESPRIT – Classe 4 SSA 6 – Enseignante : Rim Doussi

## 1. Sujet
Application web distribuée qui fait parler l'apprenant, analyse sa prise de parole par IA (transcription, prononciation,
fluidité, intonation, lexique, grammaire, cohérence) et le prépare aux certifications CECRL (B1 → C2) en français et en anglais.
Le formateur suit ses groupes, réécoute les enregistrements et ajuste les notes.

L'identité (identifiant, mot de passe, email, rôles) est gérée par **Keycloak**. Les services ne stockent que les données métier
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

## 3. Architecture
Diagramme global : `Documentation/Diagrams/Global/architecture_globale.png` (un dossier par microservice dans `Documentation/Diagrams/`).

### Infrastructure
| Composant | Port | Rôle |
|---|---|---|
| `Eureka` | 8761 | Annuaire des services |
| `Gateway` | 8089 | Point d'entrée unique (Spring Cloud Gateway) et Swagger centralisé |
| `admin-server` | 8088 | Supervision des services (Spring Boot Admin + Actuator) |
| RabbitMQ | 5672 | Événements asynchrones |
| Keycloak | 8099 | Connexion, rôles et jetons JWT (realm `Vocalibre`) |
| `Frontend` | 4200 | Application Angular, tous ses appels passent par la Gateway |

**Stack :** Java 17, Spring Boot 4.1, Spring Cloud 2025.1, Spring Data JPA / MongoDB, OpenFeign, RabbitMQ, springdoc-openapi, Keycloak 26, Angular 20, Maven et Gradle.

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

### Analyse vocale (`analysis-service`)
1. Le navigateur convertit la voix en WAV et l'envoie : `POST /api/enregistrements/audio`.
2. `recording-service` garde le fichier dans le volume Docker `audio_data` et publie `audio.received` avec le chemin du fichier.
3. `analysis-service` lit le fichier, le transcrit, calcule les scores et publie `analysis.completed`.

| Mesure | Outil ou calcul |
|---|---|
| Texte entendu | sherpa-onnx, un réseau de neurones par langue (FR, EN) |
| Grammaire | LanguageTool : fautes, corrections et règles |
| Prononciation | confiance du moteur pour chaque mot |
| Fluidité | mots par minute et silences |
| Intonation | variation de la hauteur de la voix |
| Lexique | mots différents et répétitions |
| Cohérence | mots de liaison |

Tout tourne dans le conteneur, sans clé et sans envoyer la voix à un site extérieur. Le moteur et les modèles (environ 130 Mo) sont téléchargés
pendant le premier `docker compose build`. Hors de Docker, ou sans fichier audio (test Postman), les scores sont simulés et le rapport l'indique (`modeleSTT = simulation`).
Licence des modèles : `https://huggingface.co/Banafo/Kroko-ASR`.

### État et suite
- `analysis-service` écoute vraiment l'audio (voir ci-dessous). Ses scores sont une estimation : la note du formateur reste la référence.
- Restent à faire : Config Server, stockage MinIO.

## 4. Structure du dépôt
```
Backend/          un projet par microservice + Eureka, Gateway, admin-server, config-server (à venir)
Frontend/         application Angular
Keycloak/         realm Vocalibre exporté (JSON) et thème de la page de connexion
docker-compose.yml  lance toute l'application (un Dockerfile par projet)
.github/workflows  CI/CD (GitHub Actions)
Documentation/    Dossier_Technique_SpeakUp.docx · Appels_Synchrones.txt · Appels_Asynchrones.txt
                  Diagrams/ (Global/ + un dossier par microservice) · Postman/ · Presentation/
```

## 5. Lancement

### Avec Docker (recommandé)
Seul pré-requis : Docker Desktop. À la racine du dépôt :
```bash
docker compose up --build -d   # construire et démarrer toute l'application
docker compose ps              # vérifier l'état des conteneurs
docker compose down            # tout arrêter (les données MySQL, MongoDB et feedback sont conservées)
```
Le premier lancement est plus long (téléchargement des images et des dépendances). Ouvrir ensuite `http://localhost:4200`.

- Après une modification du code, reconstruire un seul service : `docker compose up --build -d objectif-service`.
- Pour changer les mots de passe ou les options : copier `.env.example` en `.env`.
- Ports différents du lancement manuel : MySQL 3307, MongoDB 27018, management RabbitMQ 15673 (vocalibre / vocalibre).
- Les microservices sont accessibles seulement par la Gateway (`http://localhost:8089`).

### Sans Docker Compose (développement)
Arrêter d'abord les conteneurs avec `docker compose down`, car ils utilisent aussi les ports 4200, 8089, 8099, 8761 et 8088.

#### Pré-requis
- Java 17 (Maven et Gradle sont fournis par `mvnw` et `gradlew`)
- RabbitMQ (5672)
- MySQL (3306) pour recording, exam et objectif : bases créées automatiquement (identifiants dans `application.properties`)
- MongoDB (27017) pour analysis
- Docker, pour Keycloak (8099)
- Node.js 22 pour le frontend

#### Démarrage
Keycloak d'abord, avec le realm du projet (PowerShell, à la racine du dépôt) :
```powershell
docker run -d --name vocalibre-keycloak -p 8099:8099 -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin -v "${PWD}/Keycloak:/opt/keycloak/data/import" -v "${PWD}/Keycloak/themes:/opt/keycloak/themes" quay.io/keycloak/keycloak:26.3.1 start-dev --http-port=8099 --import-realm
```
Démarrer aussi RabbitMQ, MySQL et MongoDB, puis lancer chaque projet dans son propre terminal, depuis la racine du dépôt (Git Bash) :
```bash
# 1. Infrastructure, Eureka en premier
cd Backend/Eureka       && ./mvnw spring-boot:run
cd Backend/Gateway      && ./mvnw spring-boot:run
cd Backend/admin-server && ./mvnw spring-boot:run

# 2. Microservices Maven : feedback, recording, exam, certification, analysis
cd Backend/feedback-service && ./mvnw spring-boot:run

# 3. Microservices Gradle : content, objectif
cd Backend/content-service && ./gradlew bootRun

# 4. Frontend
cd Frontend && npm install && npm start
```

### Adresses utiles
| Outil | Adresse |
|---|---|
| Application | `http://localhost:4200` |
| Keycloak | `http://localhost:8099` |
| Eureka | `http://localhost:8761` |
| Spring Boot Admin | `http://localhost:8088` |
| Swagger centralisé (MS1 à MS7, bouton *Authorize*) | `http://localhost:8089/swagger-ui.html` |
| Console H2 (feedback, content, certification), sans Docker Compose | `http://localhost:<port>/h2-console` |
| Management RabbitMQ | `http://localhost:15673` (Docker Compose) ou `http://localhost:15672` |

Collection Postman pour tester les routes de la Gateway : `Documentation/Postman/`.

### Pages du frontend
| Page | Pour qui | Services appelés |
|---|---|---|
| Accueil public, vérification d'une attestation | tout le monde | `certification-service` |
| Accueil : objectif, profil sur six critères, recommandations | APPRENANT | `objectif`, `certification`, `exam`, `analysis`, `content` |
| Sujets et entraînement : micro, consentement, envoi | APPRENANT | `content`, `recording` |
| Analyse d'un enregistrement et correction reçue | APPRENANT | `recording`, `analysis`, `feedback` |
| Épreuve blanche : préparation et réponses chronométrées | APPRENANT | `exam`, `recording`, `analysis` |
| Résultats et attestation PDF | APPRENANT | `exam`, `certification`, `recording` |
| Corrections | FORMATEUR, ADMIN | `recording`, `analysis`, `feedback` |
| Création de sujets et de parcours | FORMATEUR, ADMIN | `content` |
| Administration : état des services, règles, attestations, messages | ADMIN | les sept services |

## 6. Sécurité (Keycloak)
Le realm `Vocalibre` (clients, rôles, comptes de démonstration) est exporté dans `Keycloak/Vocalibre-realm.json` et importé au démarrage.
Console d'administration : `http://localhost:8099` (admin / admin).

| Client | Usage |
|---|---|
| `gateway` | Postman : obtenir un jeton |
| `vocalibre-front` | Connexion depuis Angular (Authorization Code + PKCE) |
| `exam-service` | Jeton de service pour les messages RabbitMQ, où il n'y a pas d'utilisateur |

Comptes de démonstration, mot de passe `vocalibre` :

| Utilisateur | Rôle | Peut |
|---|---|---|
| `ahmed.bensalah`, `yasmine.trabelsi` | APPRENANT | passer une épreuve, voir ses résultats, fixer ses objectifs, télécharger son attestation |
| `leila.mansour` | FORMATEUR (français) | écouter et corriger les réponses en français, valider une note, gérer les sujets et parcours |
| `karim.jaziri` | FORMATEUR (anglais) | la même chose pour les réponses en anglais |
| `admin.vocalibre` | ADMIN | en plus : règles de certification, révocation d'une attestation, messages envoyés |

- Sans jeton valide : **401**. Avec un jeton mais sans le bon rôle : **403**.
- Un formateur corrige une seule langue : l'attribut `langue` (`FR` ou `EN`) de son compte Keycloak, copié dans le jeton. Une correction dans l'autre langue donne **403**.
- La voix (`GET /api/enregistrements/{id}/audio`) est réservée à l'apprenant concerné, au formateur de sa langue et à l'ADMIN.
- La Gateway vérifie le jeton et le rôle, puis le microservice vérifie le jeton à son tour.
- Identifiant d'une personne dans les services : claim `sub`. Audience des jetons : `vocalibre-api`.
- Tests prêts à lancer : `Documentation/Postman/`, requêtes 1 à 4.

Ces mots de passe et secrets ne servent qu'à la démonstration en local.

## 7. Gestion de projet et Git
- Kanban : [GitHub Projects](https://github.com/users/Nouha11/projects/4)
- Branches : `main` et une branche `feature/<service>` par microservice, fusionnée par Pull Request.
- Commits : Conventional Commits (`feat`, `fix`, `docs`, `chore`), chacun depuis son propre compte.
- CI/CD (GitHub Actions, onglet *Actions*) : `ci-cd.yml` teste `feedback-service` et la Gateway, puis construit et publie leurs images et celle du front ; `certification.yml` vérifie `certification-service`.

## 8. Données et licences
Aucun apprenant réel n'est enregistré. Sources : Mozilla Common Voice (CC0), speechocean762 (CC BY 4.0),
Multilingual LibriSpeech (CC BY 4.0), voix synthétiques Piper, données générées (Faker, graine fixe) et enregistrements
consentis de l'équipe. Citer les auteurs des corpus CC BY ; ne pas reproduire les sujets officiels.
