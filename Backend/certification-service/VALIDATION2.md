# MS5 · Validation individuelle de Nourchene

## Démonstration en cinq minutes

1. Depuis Backend/certification-service sous PowerShell, exécuter `.\mvnw.cmd -B test` avec le JDK 17. SecureApiTest lance un serveur HTTP sur un port aléatoire et simule uniquement le décodeur JWT. Il vérifie les permissions et le CRUD. Il ne valide ni la signature Keycloak ni le routage.
2. Pour une démo intégrée, utiliser le réseau Docker partagé et des valeurs fournies par l'équipe. Définir JWT_ISSUER (URL exacte du champ iss accessible depuis Docker), JWT_AUDIENCE (présente dans aud), EUREKA_URL, RABBIT_HOST, RABBIT_USER et RABBIT_PASSWORD dans l'environnement. Utiliser les rôles de realm ADMIN et APPRENANT. Le sub du JWT doit être l'identifiant transmis par exam-service.
3. Construire et démarrer MS5 depuis son dossier.

```powershell
docker build -t ms5:validation .
docker run -d --name certification-service --network vocalibre -e JWT_ISSUER -e JWT_AUDIENCE -e EUREKA_URL -e RABBIT_HOST -e RABBIT_USER -e RABBIT_PASSWORD ms5:validation
docker logs certification-service
```

Le réseau vocalibre doit déjà exister avec Eureka, la Gateway et les dépendances joignables. L'image active secure,docker. Hors Docker, activer explicitement secure avec SPRING_PROFILES_ACTIVE et définir les variables JWT. Le profil local par défaut est ouvert et réservé au développement isolé. H2 en mémoire perd les données au redémarrage.

4. Montrer CERTIFICATION-SERVICE dans Eureka (8761), puis ouvrir http://localhost:8089/swagger-ui.html et choisir Certification. Vérifier que les requêtes restent sur 8089. La Gateway réécrit /certification-service/v3/api-docs vers /api-docs. Elle doit transmettre Authorization. Vérifier le JSON dans le navigateur.
5. Sans jeton, GET /api/regles doit donner 401. Authorize avec le JWT APPRENANT, puis POST /api/regles doit donner 403. Avec ADMIN, GET doit donner 200. Pour le CRUD sur une base de démo, relever la règle B1, modifier son seuil par PUT puis restaurer sa valeur. Les quatre niveaux sont déjà initialisés, donc un POST identique retourne 409. Le test crudRegles vérifie suppression puis recréation en base isolée.
6. Avec un vrai apprenant, faire valider deux sessions FR B2 distinctes à 13 et 15 pour son sub. Montrer exam.graded, le niveau FR et level.estimated. POST /api/attestations avec `{"apprenantId":"<sub>","langue":"FR"}` doit retourner 201 puis 409 sur répétition. ADMIN peut révoquer avec PATCH /api/attestations/{id}/revoquer. Une nouvelle émission est alors possible. Un niveau estimé seul ne suffit pas. Une seule session réussie donne 422 et un échec Feign donne 503.
7. Montrer les commits avec `git log --oneline main..HEAD`. Après publication autorisée, ouvrir Actions → MS5 certification et montrer le résultat réel de Maven et de la vérification Docker. La CI ne déploie rien.

## Monitoring

Dans PowerShell, définir MS5_TOKEN_FILE avec le chemin absolu d'un fichier hors dépôt contenant uniquement un JWT ADMIN temporaire, sans le préfixe Bearer. Définir GRAFANA_PASSWORD et éventuellement MS5_NETWORK. Ne jamais commiter les jetons. Depuis ce dossier, lancer `docker compose -f monitoring/compose.yaml up -d`. Ouvrir http://localhost:3000 avec admin et choisir Vocalibre • Certification. Si Collecte disponible vaut 0, vérifier le réseau, la validité du jeton et son audience. Renouveler le fichier à expiration et recréer Prometheus. Pour arrêter le monitoring, utiliser `docker compose -f monitoring/compose.yaml down`.

Les jauges comptent les lignes H2 actuelles. Après révocation, EMISE diminue et REVOQUEE augmente. Les événements sans eventId ne figurent pas dans le compteur des événements mémorisés. Une collecte toutes les 15 secondes implique des requêtes de comptage. Pour une exploitation durable, prévoir une identité dédiée de lecture des métriques.

## Questions d'oral

- Pourquoi conserver Feign et RabbitMQ ? Feign vérifie les sessions au moment de la demande. Le message actualise le niveau sans attendre une demande de certificat.
- Pourquoi deux protections contre les doublons ? eventId identifie un événement livré plusieurs fois. La contrainte SQL protège deux émissions simultanées même si les requêtes HTTP sont différentes.
- Pourquoi une colonne active nullable ? H2 accepte plusieurs NULL dans cet index unique. Une seule ligne TRUE peut exister par apprenant, langue et niveau. Les anciennes révocations restent consultables.
- Comment distinguer 401, 403 et 422 ? Identité absente ou invalide, accès interdit, puis conditions métier insuffisantes.
- Que valide le JWT ? Le décodeur vérifie la signature, la période de validité, l'émetteur et l'audience. Le convertisseur lit realm_access.roles. La propriété des données repose sur sub.
- Pourquoi lb:// ? La Gateway choisit une instance découverte dans Eureka. Dans un conteneur, localhost désigne le conteneur lui-même.
- Limites à expliquer : base volatile, pas de preuve de livraison garantie en cas de panne RabbitMQ. Un événement journalisé en erreur peut être perdu.

## Exercice de modification en direct

Passer le seuil B2 de 12 à 13 via PUT /api/regles/{id} avec `{"niveau":"B2","noteMinimale":13,"nbSessionsMin":2}`. Expliquer pourquoi 12,5 et 14 ne suffisent plus. Restaurer 12. Pour changer la valeur initiale dans le code, retrouver B2 dans DataInitializer et redémarrer avec une base vide. Ajouter un test à la limite exacte du seuil et un juste en dessous.

## Télécharger une attestation et contrôler son QR

Après émission, conserver le champ id du JSON. Dans Swagger, appeler GET /api/attestations/{id}/pdf avec le jeton du titulaire ou ADMIN. Le document est créé à la demande avec PDFBox. ZXing encode un lien de contrôle, sans JWT. En profil secure, un visiteur sans jeton reçoit 401, un autre apprenant reçoit 403. Une révocation interdit le téléchargement (410).

Le QR ouvre GET /api/attestations/controle/{code}. Le service renvoie une page publique minimale avec numéro, langue, niveau, date et statut. Comparer ces éléments à ceux du document. Le code confirme une entrée du registre. Il ne signe pas le PDF et ne confirme pas l’identité du porteur. Pour une vérification nominative autorisée, utiliser la route authentifiée /api/attestations/verifier/{code}. Un code inconnu donne 404 et une révocation donne 410. Le registre H2 disparaît au redémarrage.

Pour une démonstration sur téléphone, définir CERTIFICATION_PUBLIC_URL avant le démarrage de MS5 avec l’origine HTTPS de la Gateway accessible au téléphone, puis télécharger à nouveau le PDF. Par défaut http://localhost:8089 désigne la machine qui ouvre le lien. Pour un essai direct sur le PC, utiliser http://localhost:8087. La Gateway doit autoriser GET /api/attestations/controle/* sans jeton et conserver les protections des autres routes. Ne pas publier le code de contrôle dans des logs ou des captures partagées.

Le test SecureApiTest.documentEtControle produit target/demo.pdf et target/demo.png avec des données fictives, relit le QR sur une image puis vérifie la révocation. Ce document sert uniquement à la prévisualisation. Son code de test ne correspond pas à une entrée du registre en fonctionnement.
