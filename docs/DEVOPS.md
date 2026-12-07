# Docker, CI et déploiement

## Prérequis

- Docker Engine et Docker Compose v2 (la commande `docker compose up --wait` doit être disponible).
- Le contexte Docker `default`, utilisé par l'installation Axon existante.
- Java 21 et Node.js 22.14.0 seulement pour les builds locaux hors conteneur.

Les services écoutent uniquement sur le réseau Compose, sauf les ports de développement
liés à `127.0.0.1`. Le navigateur ouvre `http://localhost:8080` pour l'interface et
`http://localhost:8888` pour appeler directement la Gateway. Le proxy Nginx du frontend
transmet `/api/` à `gateway-service:8888`.

## Démarrage avec Docker Compose

Depuis la racine du dépôt :

```sh
cp .env.example .env
docker --context default compose config --quiet
docker --context default compose up --build -d
docker --context default compose ps
```

`OPENAI_API_KEY` est facultative : la stack et les tests des autres services fonctionnent
sans modèle IA. Pour utiliser le chatbot, définissez la clé dans le `.env` local ignoré
par Git ou dans le gestionnaire de secrets de la machine cible. Ne la placez jamais dans
`config-repo`, une image ou un fichier versionné.

Les bases H2 des bénéficiaires et des virements ont des volumes distincts.
Les volumes Axon préexistants `examen-sd_axon-data` et `examen-sd_axon-events` sont
réutilisés ; le nom de projet et le réseau `examen-sd_default` sont conservés.
Le changement du nom d'hôte Axon annoncé peut recréer son conteneur au prochain
`compose up`, mais ne supprime pas ses volumes. N'utilisez pas `docker compose down -v`.

Arrêt sans suppression des données :

```sh
docker --context default compose stop
```

Redémarrage et consultation des logs :

```sh
docker --context default compose start
docker --context default compose logs -f gateway-service
```

## Exécution locale des applications

Pour lancer les applications Java depuis l'hôte, démarrez uniquement Axon, Config
Server et Eureka avec Compose. Leurs ports de développement sont publiés sur loopback :

```sh
docker --context default compose up -d axonserver config-service discovery-service
./mvnw -B -ntp verify
java -jar beneficiary-service/target/beneficiary-service-0.0.1-SNAPSHOT.jar
```

Démarrez ensuite les autres applications depuis des terminaux distincts. En exécution
locale, les valeurs par défaut de configuration utilisent `localhost`. Pour le frontend
en mode développement, utilisez `cd frontend && npm ci && npm start` ; son proxy Angular
redirige `/api` vers `http://localhost:8888`. Ne lancez pas à la fois un service sur
l'hôte et son équivalent Compose : les ports peuvent entrer en conflit.

## Pipeline GitHub Actions

`.github/workflows/ci-cd.yml` vérifie les six modules Spring Boot avec Java 21, installe
les dépendances frontend via `npm ci`, construit Angular en production et lance Karma
si des fichiers `*.spec.ts` sont présents. Les sept images sont ensuite construites pour
validation. Les pull requests n'ont besoin ni d'une clé OpenAI ni d'un serveur cible et
ne publient pas d'images.

Une publication GHCR est déclenchée uniquement sur un push vers `main`, un tag `v*` ou
`workflow_dispatch`. Les images sont taguées avec le SHA complet du commit, jamais avec
`latest`. Le workflow a besoin de `GITHUB_TOKEN` pour publier ; `packages: write` n'est
accordé qu'au job de publication.

Pour demander un déploiement, exécutez manuellement le workflow et activez son paramètre
`deploy`. Configurez ces secrets de dépôt ou d'environnement GitHub :

| Secret | Usage |
|---|---|
| `DEPLOY_HOST` | Nom DNS ou adresse de l'hôte Docker autorisé |
| `DEPLOY_USER` | Compte SSH dédié au déploiement |
| `DEPLOY_PORT` | Port SSH, facultatif (22 par défaut) |
| `DEPLOY_PATH` | Répertoire absolu de la stack, par exemple `/opt/examen-sd` |
| `DEPLOY_SSH_KEY` | Clé privée du compte de déploiement |
| `DEPLOY_KNOWN_HOSTS` | Entrée `known_hosts` vérifiée hors bande pour cet hôte |
| `OPENAI_API_KEY` | Facultatif ; clé nécessaire uniquement au chatbot |

L'hôte doit avoir Docker Compose v2, un accès réseau à GHCR et les droits de déploiement
requis. Le workflow copie `compose.yaml`, `config-repo/` et un `.env` temporaire protégé,
se connecte à GHCR en lecture seule, télécharge les images puis lance `compose up --wait`.
Le frontend est lié par défaut à `127.0.0.1:8080` ; configurez un reverse proxy HTTPS
sur l'hôte si l'interface doit être accessible publiquement. Aucun serveur cible n'a été
fourni pour ce projet, donc aucun déploiement distant n'a été exécuté.

## Retour à une version précédente

Dans le `.env` du serveur, remplacez `IMAGE_TAG` par le SHA du commit précédent,
puis exécutez :

```sh
docker compose pull
docker compose up -d --no-build --wait
```

Les migrations de schéma ne sont pas automatisées. Les volumes H2/Axon restent attachés
à la stack lors du remplacement d'images ; restaurer une image ne restaure pas une base
modifiée ultérieurement.

## Captures pour le rapport

1. `docker compose ps` affichant les services `healthy`.
2. `http://localhost:8080` avec une page Angular chargée.
3. `http://localhost:8888/api/beneficiaries` puis `/api/transfers`, réponses accessibles via la Gateway.
4. Axon Server sur `http://localhost:8024`, avec Axon connecté et les volumes persistants.
5. Onglet Actions montrant succès des jobs backend, frontend et build Docker.
6. Publication GHCR montrant les tags SHA, sans afficher de secrets.
7. Pour le déploiement, `docker compose ps` sur l'hôte et la page derrière le reverse proxy HTTPS.
