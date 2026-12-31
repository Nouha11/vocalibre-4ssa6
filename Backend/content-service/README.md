# MS2 – content-service

Catalogue pédagogique de Vocalibre : **parcours**, **banque de sujets d'oral** (FR/EN, B1 → C2, par type de tâche, avec questions de relance) et **recommandations d'exercices** ciblant les erreurs récurrentes de l'apprenant.

| | |
|---|---|
| Responsable | Étudiant 2 – Mehdi Sghaier (@mehdi-sg) |
| Port | 8082 |
| Base | H2 (`jdbc:h2:mem:contentdb`, console `/h2-console`) |
| Swagger | http://localhost:8082/swagger-ui.html |
| Route Gateway | `/api/parcours/**`, `/api/sujets/**`, `/api/recommandations/**` → `lb://content-service` |
| Défi technique | Moteur de recommandation à règles (erreurs récurrentes × catalogue) |

## 1. Responsabilités (contexte borné)
- **Fait** : gérer le contenu rédigé par les formateurs (parcours, sujets, relances), tirer un sujet au sort, recommander des sujets.
- **Ne fait pas** : analyser l'audio (analysis-service), noter un examen (exam-service), gérer les comptes (Keycloak).

## 2. Base de données – pourquoi H2
Contenu de faible volume, rédigé par les formateurs, relations simples (Parcours N-N SujetOral). H2 est embarqué : le service démarre seul, sans serveur de base, et un **script de seed versionné** (`data.sql`) recharge les mêmes sujets de démonstration à chaque démarrage. Limite assumée : en mémoire, les données sont perdues à l'arrêt – acceptable puisque le seed les recrée ; passage en mode fichier (`jdbc:h2:file:`) possible sans changer le code.

## 3. Entités
Diagramme : `Documentation/Diagrams/MS2-Content-Service/MS2_content-service_diagramme_classes.png`.

| Entité | Attributs | Relations |
|---|---|---|
| **Parcours** | id : Long, titre, description, langue : Langue, niveau : NiveauCECRL, auteurId : String, dateCreation | contient 1..* SujetOral, ordonnés (table de jointure `parcours_sujet`) ; un sujet peut appartenir à 0..* parcours |
| **SujetOral** | id : Long, intitule, theme, langue, niveau, typeTache : TypeTache, documentDeclencheur, dureePreparationSec : int, dureeParoleSec : int, relances : List\<String\>, competencesCiblees : Set\<TypeErreur\>, auteurId | appartient à 0..* Parcours |
| **ProfilErreurs** | id : Long, apprenantId : String, langue, typeErreur : TypeErreur, occurrences : int, derniereMiseAJour | copie locale des erreurs de l'apprenant, alimentée par `analysis.completed` ; unique (apprenantId, langue, typeErreur) |
| *EvenementTraite* (table technique) | eventId : String (PK), type, dateTraitement | mémorise les événements déjà traités (idempotence) |

Énumérations : `Langue {FR, EN}` · `NiveauCECRL {B1, B2, C1, C2}` · `TypeTache {ENTRETIEN, MONOLOGUE, INTERACTION, EXPOSE_DEBAT, DESCRIPTION_IMAGE}` · `TypeErreur {PRONONCIATION, FLUIDITE, INTONATION, LEXIQUE, GRAMMAIRE, COHERENCE}`.

- `apprenantId` et `auteurId` = identifiant Keycloak : **référence par identifiant, jamais de clé étrangère** vers un autre service.
- `relances` et `competencesCiblees` sont des `@ElementCollection` (tables `sujet_relance`, `sujet_competence`).
- Les **recommandations ne sont pas stockées** : elles sont calculées à la demande en croisant les types d'erreur de l'apprenant avec `SujetOral.competencesCiblees`.

## 4. Contrat d'API (via la Gateway)

| Méthode | URI | Description | Rôle | Codes |
|---|---|---|---|---|
| GET | `/api/parcours?langue=&niveau=` | Lister / filtrer les parcours | tous | 200, 400, 401 |
| POST | `/api/parcours` | Créer un parcours (400 si un sujet n'existe pas ou n'est pas dans la langue du parcours) | FORMATEUR, ADMIN | 201 (+ `Location`), 400, 401, 403 |
| GET | `/api/parcours/{id}` | Consulter un parcours et ses sujets (appelé par objectif-service) | tous | 200, 401, 404 |
| PUT | `/api/parcours/{id}` | Modifier un parcours | FORMATEUR, ADMIN | 200, 400, 401, 403, 404 |
| DELETE | `/api/parcours/{id}` | Supprimer un parcours (ses sujets restent) | FORMATEUR, ADMIN | 204, 401, 403, 404 |
| GET | `/api/sujets?langue=&niveau=&type=` | Rechercher des sujets | tous | 200, 400, 401 |
| GET | `/api/sujets/{id}` | Consulter un sujet (appelé par recording-service) | tous | 200, 401, 404 |
| GET | `/api/sujets/aleatoire?langue=&niveau=&type=` | Tirer un sujet au sort, avec relances (appelé par exam-service) | tous | 200, 400, 401, 404 |
| POST | `/api/sujets` | Créer un sujet | FORMATEUR, ADMIN | 201 (+ `Location`), 400, 401, 403 |
| PUT | `/api/sujets/{id}` | Modifier un sujet | FORMATEUR, ADMIN | 200, 400, 401, 403, 404 |
| DELETE | `/api/sujets/{id}` | Supprimer un sujet (409 s'il est utilisé dans un parcours) | FORMATEUR, ADMIN | 204, 401, 403, 404, 409 |
| GET | `/api/recommandations?apprenantId=&langue=` | Sujets recommandés selon les erreurs récurrentes | APPRENANT (lui-même), FORMATEUR, ADMIN | 200, 400, 401, 403 |

401 = jeton absent ou invalide, 403 = rôle insuffisant, ou recommandations d'un autre apprenant. Le rôle est vérifié par la Gateway puis par le service (`@PreAuthorize`).
`/recommandations` ne renvoie pas 404 pour un apprenant inconnu : content-service ne possède pas les apprenants. Sans erreur connue, il renvoie une liste vide (200).

## 5. Interactions

content-service appelle **un seul** service, analysis-service (avec repli), et ne crée aucun cycle d'appels synchrones (carte complète : `Documentation/Appels_Synchrones.txt`).

| Type | Partenaire | Données échangées | Justification |
|---|---|---|---|
| Appelle (sync, OpenFeign) | analysis-service | `GET /api/analyses/apprenants/{id}/erreurs` | Recommander des sujets selon les erreurs de l'apprenant ; si analysis est indisponible : repli Resilience4j sur la copie locale `ProfilErreurs` |
| Appelé par (sync, OpenFeign) | objectif-service | `GET /api/parcours?langue=&niveau=`, `GET /api/parcours/{id}` | Rattacher un parcours de préparation à l'objectif de certification de l'apprenant |
| Appelé par (sync, OpenFeign) | recording-service | `GET /api/sujets/{id}` | Vérifier le sujet d'un enregistrement |
| Appelé par (sync, OpenFeign) | exam-service | `GET /api/sujets/aleatoire` | Tirer le sujet d'une épreuve blanche |
| Consomme (async, RabbitMQ) | `analysis.completed` (analysis-service, queue `analysisCompletedContentQueue`) | eventId, apprenantId, langue, niveauEstime, erreursParType | Mettre à jour la copie locale `ProfilErreurs` sans que l'apprenant attende |

**Moteur de recommandation (règles)** : pour l'apprenant et la langue demandés, prendre ses types d'erreur les plus fréquents (analysis-service, ou `ProfilErreurs` en repli), sélectionner les sujets de même langue dont `competencesCiblees` contient ce type, trier par nombre d'occurrences, garder les 5 premiers.

**Idempotence** : avant de traiter un événement, vérifier si son `eventId` est dans `EvenementTraite` ; si oui, l'ignorer, sinon le traiter et l'enregistrer dans la même transaction.

## 6. Comportement en cas de panne
- **analysis-service indisponible ou lent (plus de 3 s)** : repli, les recommandations sont calculées sur la dernière copie locale `ProfilErreurs`. Si 50 % des derniers appels échouent, le circuit breaker s'ouvre pendant 10 s : analysis n'est plus appelé.
- **RabbitMQ indisponible** : les recommandations restent calculées sur la dernière copie locale `ProfilErreurs` ; les événements, en files durables, sont consommés au redémarrage.
- **Message illisible** : il est journalisé puis ignoré.
- **Événement reçu deux fois** : `eventId` déjà présent dans `EvenementTraite` → ignoré.
- **content-service lui-même en panne** : ses appelants renvoient 503 (exam-service : session non créée ; recording-service : enregistrement refusé ; objectif-service : objectif non créé).

## 7. Lancement
```bash
./gradlew bootRun        # Java 17 – démarre même sans Eureka ni Config Server
```

## 8. Code et tests
Couches : `controller` (HTTP, rôles) → `service` (règles métier) → `repository` (JPA). Les erreurs sont traduites en codes HTTP par `GlobalExceptionHandler`.
```bash
./gradlew test           # règles métier (Mockito) et sécurité 401 / 403 (MockMvc)
```

## 9. Valeur ajoutée : CI/CD et déploiement dans le cloud
À chaque push, `.github/workflows/content.yml` lance les tests, construit l'image Docker, la démarre avec Keycloak et vérifie l'API avec de vrais jetons. Sur `main`, l'image est ensuite publiée sur `ghcr.io`, puis déployée sur KillerCoda : voir `deploy/content-cloud/README.md`.
