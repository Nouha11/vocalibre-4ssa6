#!/usr/bin/env bash
# Demarre content-service + Keycloak, puis verifie l'API avec de vrais jetons.
# Utilise dans le cloud (KillerCoda) et par la CI : un test en echec arrete tout (code 1).
set -euo pipefail
cd "$(dirname "$0")"

API=http://localhost:8082
KC=http://localhost:8099/realms/Vocalibre

attendre() { # nom url
  printf 'Attente de %s ' "$1"
  for _ in $(seq 1 90); do
    if curl -fs -o /dev/null "$2"; then echo ' OK'; return; fi
    printf '.'; sleep 2
  done
  echo ' ECHEC'; docker compose logs --tail 60; exit 1
}

# Secret du client "gateway", lu dans le realm exporte du projet
SECRET=$(python3 -c "import json; r = json.load(open('../../Keycloak/Vocalibre-realm.json', encoding='utf-8')); print(next(c['secret'] for c in r['clients'] if c['clientId'] == 'gateway'))")

jeton() { # utilisateur
  curl -fsS "$KC/protocol/openid-connect/token" -d grant_type=password -d client_id=gateway \
    -d "client_secret=$SECRET" -d "username=$1" -d password=vocalibre \
    | python3 -c "import json, sys; print(json.load(sys.stdin)['access_token'])"
}

verifier() { # code attendu, description, arguments de curl
  local attendu=$1 titre=$2 recu; shift 2
  recu=$(curl -s -o /tmp/reponse.json -w '%{http_code}' "$@")
  if [ "$recu" = "$attendu" ]; then echo "[OK]    $recu  $titre"
  else echo "[ECHEC] $recu au lieu de $attendu  $titre"; cat /tmp/reponse.json; exit 1; fi
}

docker compose up -d
attendre Keycloak "$KC"
attendre content-service "$API/actuator/health"

APPRENANT=$(jeton ahmed.bensalah)
FORMATEUR=$(jeton leila.mansour)
JSON='Content-Type: application/json'

echo; echo '--- API de content-service ---'
verifier 401 'sans jeton' "$API/api/sujets"
verifier 200 'apprenant : lire les sujets' -H "Authorization: Bearer $APPRENANT" "$API/api/sujets"
verifier 403 'apprenant : creer un sujet (mauvais role)' -H "Authorization: Bearer $APPRENANT" -H "$JSON" \
  -d '{"intitule":"Test","langue":"FR","niveau":"B1","typeTache":"MONOLOGUE"}' "$API/api/sujets"
verifier 403 "apprenant : recommandations d'un autre apprenant" -H "Authorization: Bearer $APPRENANT" \
  "$API/api/recommandations?apprenantId=2"
verifier 201 'formateur : creer un sujet' -H "Authorization: Bearer $FORMATEUR" -H "$JSON" \
  -d '{"intitule":"Parlez de votre ville.","langue":"FR","niveau":"B1","typeTache":"MONOLOGUE"}' "$API/api/sujets"
verifier 400 'formateur : parcours avec un sujet inexistant' -H "Authorization: Bearer $FORMATEUR" -H "$JSON" \
  -d '{"titre":"Test","langue":"FR","niveau":"B1","sujetIds":[1,999]}' "$API/api/parcours"
verifier 409 'formateur : supprimer un sujet utilise dans un parcours' -X DELETE \
  -H "Authorization: Bearer $FORMATEUR" "$API/api/sujets/1"
verifier 200 'formateur : recommandations sans analysis-service (repli)' -H "Authorization: Bearer $FORMATEUR" \
  "$API/api/recommandations?apprenantId=apprenant-demo&langue=FR"
grep -q GRAMMAIRE /tmp/reponse.json || { echo '[ECHEC] le repli ProfilErreurs ne repond pas'; exit 1; }

echo; echo "Tout est correct. Swagger : $API/swagger-ui.html"
