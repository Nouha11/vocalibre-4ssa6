# Keycloak dans Docker

Console : http://localhost:8099 (admin / admin par defaut).

Le realm `Vocalibre` (`Vocalibre-realm.json`) est importe au demarrage de Keycloak,
seulement s'il n'existe pas encore. Comptes de demonstration : voir le README a la racine.

La page de connexion aux couleurs de Vocalibre est dans `themes/vocalibre` (elle part du theme standard de Keycloak).

## Services qui verifient le jeton

La Gateway et les sept microservices. Sans jeton : 401. Mauvais role : 403.
Pour certification-service, c'est le profil `secure` (`CERTIFICATION_PROFILES`) qui active la verification.

## Reimporter un realm modifie

```
docker compose rm -sf keycloak
docker volume rm vocalibre_keycloak_data
docker compose up -d keycloak
```
Tout ce qui a ete cree dans la console sans etre exporte est perdu.
