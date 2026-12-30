# Keycloak dans Docker

Console : http://localhost:8099 (admin / admin par defaut).

Le realm `Vocalibre` (`Vocalibre-realm.json`) est importe au demarrage de Keycloak,
seulement s'il n'existe pas encore. Comptes de demonstration : voir le README a la racine.

## Services qui verifient le jeton

- Gateway, feedback-service et analysis-service : toujours.
- certification-service : seulement avec `CERTIFICATION_PROFILES=secure,docker` dans `.env`.
  Avant de l'activer, objectif-service doit transmettre le jeton dans ses appels Feign, sinon il recoit 401.

## Reimporter un realm modifie

```
docker compose rm -sf keycloak
docker volume rm vocalibre_keycloak_data
docker compose up -d keycloak
```
Tout ce qui a ete cree dans la console sans etre exporte est perdu.
