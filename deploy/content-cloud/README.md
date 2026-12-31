# Déploiement de content-service (MS2) dans le cloud

```
git push -> GitHub Actions : tests -> image -> vérification -> ghcr.io
                                                                  |
                       machine cloud (KillerCoda) : docker pull <-+
```
L'image n'est pas reconstruite dans le cloud : on lance exactement celle que la CI a testée.

## Démonstration sur KillerCoda
1. Ouvrir https://killercoda.com/playgrounds, se connecter, lancer le playground **Ubuntu**.
2. Dans le terminal :
```bash
git clone --depth 1 https://github.com/Nouha11/speakup-4ssa6.git
bash speakup-4ssa6/deploy/content-cloud/demo.sh
```
3. Swagger depuis internet : menu **Traffic / Ports**, port **8082**, puis ajouter `/swagger-ui.html` à l'adresse.

## Tolérance aux pannes
```bash
cd speakup-4ssa6/deploy/content-cloud
docker compose kill content-service          # panne
docker compose up -d                         # le service revient avec la même image
```
Dans ce déploiement, analysis-service est absent : `/api/recommandations` répond quand même grâce au repli Resilience4j.

## Limites
- KillerCoda est une plateforme de test : la machine est supprimée à la fin de la session.
- Seuls content-service et Keycloak sont déployés ; l'application complète se lance avec le `docker-compose.yml` à la racine.
- Sur une machine durable (AWS EC2), les mêmes commandes fonctionnent, avec HTTPS et d'autres mots de passe.
