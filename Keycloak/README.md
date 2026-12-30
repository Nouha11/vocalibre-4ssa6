# Keycloak dans Docker

Console : http://localhost:8099 (admin / admin par defaut).

Le realm `Vocalibre` (`Vocalibre-realm.json`) est importe au demarrage de Keycloak,
seulement s'il n'existe pas encore. Comptes de demonstration : voir le README a la racine.

## Services qui verifient le jeton

- Gateway, feedback-service, analysis-service et objectif-service : toujours.
- certification-service : seulement avec `CERTIFICATION_PROFILES=secure,docker` dans `.env`.
  objectif-service transmet le jeton de l'utilisateur dans ses appels Feign.

## Reimporter un realm modifie

```
docker compose rm -sf keycloak
docker volume rm vocalibre_keycloak_data
docker compose up -d keycloak
```
Tout ce qui a ete cree dans la console sans etre exporte est perdu.
