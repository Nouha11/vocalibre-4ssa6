# objectif-service (MS6) sur Kubernetes

Objectif : montrer l'**orchestration**, le **load balancing** et la **tolérance aux pannes**.

```
                      Service objectif-service (localhost:30086)
                         |                    |
                  copie 1 (pod)         copie 2 (pod)
                         |                    |
                         +------ MySQL -------+
Keycloak : jetons JWT (localhost:30099)
Eureka, certification-service, content-service : appels OpenFeign du détail d'un objectif
```

| Fichier | Contenu |
|---|---|
| `kind/cluster.yaml` | le cluster local `vocalibre` |
| `objectif-service.yaml` | Deployment (copies, sondes, mémoire) et Service (load balancing) |
| `mysql.yaml` | base de données, mot de passe (Secret) et disque (PersistentVolumeClaim) |
| `keycloak.yaml` | Keycloak avec le realm du projet |
| `dependances.yaml` | Eureka, certification-service et content-service |

Limite : RabbitMQ, la Gateway et les autres microservices restent dans Docker Compose. Ici, on appelle objectif-service directement.

## 1. Installation (une seule fois, avant la démonstration)

Pré-requis : Docker Desktop, `kubectl` et `kind`. Commandes PowerShell, à la racine du dépôt :
```powershell
docker compose build objectif-service eureka certification-service content-service
kind create cluster --config k8s/kind/cluster.yaml
kind load docker-image --name vocalibre vocalibre/objectif-service:1.0 vocalibre/eureka:1.0 vocalibre/certification-service:1.0 vocalibre/content-service:1.0
kubectl create configmap keycloak-realm --from-file=Keycloak/Vocalibre-realm.json
kubectl apply -f k8s/
kubectl rollout status deploy/objectif-service --timeout=15m
```
La première fois, le téléchargement de MySQL et de Keycloak peut prendre plusieurs minutes.
S'il manque de la mémoire, arrêter Docker Compose : `docker compose stop`.

## 2. Démonstration

Vérifier d'abord que `kubectl` utilise le bon cluster :
```powershell
kubectl config use-context kind-vocalibre
kubectl get pods
```

### Mise à l'échelle : passer à 2 copies
```powershell
kubectl scale deploy/objectif-service --replicas=2
kubectl rollout status deploy/objectif-service
kubectl get pods -l app=objectif-service
```

### Load balancing : les copies se partagent les requêtes
`/actuator/info` donne le nom de la copie (pod) qui a répondu :
```powershell
1..20 | ForEach-Object { (curl.exe -s http://localhost:30086/actuator/info | ConvertFrom-Json).app.pod } | Group-Object | Select-Object Count, Name
```

### Sécurité : le jeton Keycloak est toujours vérifié
```powershell
curl.exe -s -o NUL -w "%{http_code}\n" http://localhost:30086/api/objectifs      # 401
$corps = @{ grant_type='password'; client_id='gateway'; client_secret='vocalibre-gateway-secret'; username='ahmed.bensalah'; password='vocalibre' }
$jeton = (Invoke-RestMethod -Method Post -Body $corps http://localhost:30099/realms/Vocalibre/protocol/openid-connect/token).access_token
curl.exe -s -H "Authorization: Bearer $jeton" http://localhost:30086/api/objectifs/1
```

### Tolérance aux pannes : supprimer une copie pendant que les requêtes continuent
Terminal 1, celui où `$jeton` est défini (`Ctrl+C` pour arrêter). Il doit toujours afficher 200 :
```powershell
while ($true) { curl.exe -s -o NUL -w "%{http_code} " -H "Authorization: Bearer $jeton" http://localhost:30086/api/objectifs; Start-Sleep -Milliseconds 300 }
```
Terminal 2 :
```powershell
$pod = kubectl get pod -l app=objectif-service -o jsonpath='{.items[0].metadata.name}'
kubectl delete pod $pod
kubectl get pods -l app=objectif-service      # une nouvelle copie a deja ete creee
```

## 3. Arrêter

```powershell
docker stop vocalibre-control-plane      # pause : docker start vocalibre-control-plane pour reprendre
kind delete cluster --name vocalibre     # tout supprimer
```

## 4. Questions possibles

- **Pod, Deployment, Service ?** Le pod fait tourner le conteneur. Le Deployment garde le nombre de pods demandé. Le Service donne une adresse unique et répartit les requêtes entre les pods prêts.
- **Pourquoi aucune erreur quand on supprime une copie ?** L'autre copie répond. La copie supprimée attend 5 secondes (`preStop`) : elle est retirée du Service et finit ses requêtes avant de s'arrêter.
- **À quoi servent les sondes ?** `startupProbe` laisse le temps de démarrer, `readinessProbe` décide si le pod reçoit des requêtes, `livenessProbe` redémarre un conteneur bloqué.
- **Pourquoi peut-on multiplier les copies ?** Le service ne garde rien en mémoire : les données sont dans MySQL et l'utilisateur est dans le jeton JWT.
- **Pourquoi commencer avec une seule copie ?** Elle crée les tables et les données de test. Deux copies démarrées ensemble sur une base vide pourraient les insérer deux fois.
- **Et si MySQL tombe ?** Kubernetes le recrée et ses données restent sur le disque (PersistentVolumeClaim). Mais il n'a qu'une copie : le service est coupé pendant ce temps.
- **Pourquoi `/actuator/health` affiche parfois 503 juste après un changement de copie ?** Cette page contient aussi l'avis d'Eureka, mis à jour avec quelques secondes de retard. L'API répond normalement, et Kubernetes utilise seulement `/liveness` et `/readiness`.
- **Différence avec Eureka ?** Eureka fait l'annuaire côté application : l'appelant choisit l'instance (OpenFeign). Le Service Kubernetes répartit les requêtes côté réseau.
- **Différence avec Docker Compose ?** Compose lance des conteneurs sur une machine. Kubernetes surveille en plus leur état, les remplace et peut les répartir sur plusieurs machines.
