# Examen systèmes distribués — Ahmed Douyry

## Étape 1 : bénéficiaires (CQRS / Event Sourcing)

Java 21, Maven, Spring Boot 3.4.3, Axon Framework 4.10.3.
Structure inspirée de https://github.com/Hafssa-MI/Event-Sourcing-CQRS-Spring-Axon.

Le parent Maven regroupe six modules. beneficiary-service et transfer-service sont
implémentés. Les autres modules restent des squelettes.

### Démarrage depuis la racine

    docker --context default compose up -d axonserver
    mvn -pl beneficiary-service -am clean verify
    java -jar beneficiary-service/target/beneficiary-service-0.0.1-SNAPSHOT.jar

Swagger : http://localhost:8081/swagger-ui/index.html
Axon Server : http://localhost:8024
État du service : http://localhost:8081/actuator/health

Ne lancez pas une deuxième instance si le port 8081 est déjà utilisé.

### Architecture

POST → CommandGateway → BeneficiaryAggregate → BeneficiaryCreatedEvent
→ Axon Server (Event Store) → BeneficiaryEventHandler → H2 (projection).

GET → QueryGateway → BeneficiaryQueryHandler → BeneficiaryRepository.

L'agrégat valide les commandes ; les EventSourcingHandler reconstruisent son état
sans refaire la validation externe. Le processeur de projection est asynchrone.
Une lecture peut donc nécessiter une courte attente après la création.
H2 sur fichier conserve la projection et les jetons de suivi ; les volumes Docker
conservent les événements Axon. Exécuter le JAR depuis la racine pour conserver
le même chemin relatif de base de données.

### Règles POC

- Nom et prénom non vides, au maximum 100 caractères.
- Type PHYSIQUE ou MORALE.
- RIB composé de 24 chiffres ; un RIB entièrement nul est refusé.
- Le contrôle du RIB est une méthode privée simulant une réponse bancaire.
  Il ne calcule pas une clé RIB et ne garantit pas l'existence d'un compte.
- Aucun événement n'est émis pour une commande métier refusée.
- L'identifiant est généré côté serveur.

### Tests

    mvn -pl beneficiary-service -am test
    python3 scripts/test-beneficiaries.py

Les tests Maven utilisent un Event Store JPA embarqué isolé, sans Docker.
Le script HTTP vérifie l'application réelle connectée à Axon Server.
Le script crée un bénéficiaire de démonstration à chaque exécution.

### Captures pour le rapport

1. IntelliJ : modules Maven puis packages commands, events et query.
2. Terminal : fin des tests Maven, nombre de tests et BUILD SUCCESS.
3. Swagger POST /api/beneficiaries : création valide, HTTP 201 et identifiant.
4. Swagger POST avec RIB "123" : HTTP 400 et BUSINESS_RULE_VIOLATION.
5. Swagger GET /api/beneficiaries : HTTP 200 et bénéficiaire créé.
6. Axon Server : application beneficiary-service connectée ; événement
   BeneficiaryCreatedEvent dans le contexte default.
7. Facultatif : H2, table BENEFICIARIES contenant la projection.

Corps JSON pour Swagger :

    {
      "nom": "Douyry",
      "prenom": "Ahmed",
      "rib": "123456789012345678901234",
      "typePersonne": "PHYSIQUE"
    }

Conserver les captures dans docs/captures/.
La console H2 de développement est accessible à /h2-console :
URL jdbc:h2:file:./data/beneficiaries, utilisateur sa, mot de passe vide.

La sécurité, la gateway, la découverte et MCP seront traités
dans les prochaines étapes. Les consoles actuelles servent au POC local.

## Étape 2 : virements (CQRS / Event Sourcing)

### Démarrage depuis la racine

    mvn -pl transfer-service -am package
    java -jar transfer-service/target/transfer-service-0.0.1-SNAPSHOT.jar

Swagger : http://localhost:8082/swagger-ui/index.html
Les deux services utilisent le même Axon Server et des bases H2 distinctes.

### Règles métier retenues

- Montant strictement supérieur à 100 DH, au maximum deux décimales.
- La méthode privée hasSufficientBalance simule un solde de 10000 DH par
  compte source. Un montant égal à ce solde est accepté.
- Simulation uniquement : aucun débit ni réservation réelle ; les virements
  successifs ne diminuent pas le solde simulé.
- RIB source : 24 chiffres, pas entièrement nul.
- Identifiant du bénéficiaire obligatoire. La vérification de son existence
  dans l'autre microservice n'est pas implémentée à cette étape.
- Date générée par le serveur ; types NORMAL et INSTANTANE.
- État initial PENDING.
- Transitions autorisées : PENDING vers EXECUTED, REJECTED ou CANCELED.
- Les états finaux sont immuables ; une transition vers le même état est refusée.
- Aucun événement n'est produit lorsqu'une règle métier est violée.

L'événement TransferCreatedEvent alimente la projection H2 ; TransferStatusUpdatedEvent
met à jour son état. L'état de l'agrégat est reconstruit à partir de ces événements.
Les contrôles de solde sont exécutés sur la commande, jamais lors du replay.
Les réponses de liste utilisent une enveloppe typée pour le transport JSON via Axon.

### Endpoints

- POST /api/transfers
- PATCH /api/transfers/{id}/status
- GET /api/transfers
- GET /api/transfers/{id}
- GET /api/transfers?beneficiaryId=...

Exemple de création (remplacer beneficiaryId par un identifiant réellement créé) :

    {
      "beneficiaryId": "IDENTIFIANT_BENEFICIAIRE",
      "sourceRib": "123456789012345678901234",
      "amount": 500,
      "description": "Virement de démonstration",
      "type": "NORMAL"
    }

Exemple de changement d'état :

    {"status": "EXECUTED"}

### Tests et captures

    python3 scripts/test-transfers.py

Le script utilise un bénéficiaire existant et crée un virement de démonstration.
Les tests Maven couvrent les seuils de montant, les données obligatoires,
les 16 combinaisons de transitions et la reconstruction de l'état via les événements.
Le script HTTP couvre le transport réel via Axon Server et les projections JPA.

Captures à conserver dans docs/captures/ :

1. POST valide : réponse 201, identifiant et état PENDING.
2. POST avec amount=100 : réponse 400, montant strictement supérieur à 100 requis.
3. POST avec amount=10000.01 : réponse 400, solde insuffisant.
4. PATCH PENDING vers EXECUTED : réponse 200.
5. PATCH EXECUTED vers CANCELED : réponse 400, transition interdite.
6. GET par identifiant : le virement est toujours EXECUTED.
7. Axon Server : événements TransferCreatedEvent et TransferStatusUpdatedEvent.
8. Résumé des tests Maven et HTTP, sans les relancer :
   tail -25 work/transfer-verify.log
   cat work/transfer-http-tests.log

## Étape 3 : chatbot OpenAI et MCP

Spring AI 1.0.0. Les services métier exposent des serveurs MCP SSE sur /sse.
Le chatbot sur le port 8083 découvre leurs outils via de vraies connexions MCP.

Outils en lecture seule :
- beneficiary-service : listBeneficiaries, getBeneficiaryById.
- transfer-service : listTransfers, getTransferById, getTransfersByBeneficiary.

Chaque outil passe par QueryGateway ; aucun outil ne permet une écriture.
Les endpoints de diagnostic du chatbot montrent la découverte et les appels MCP,
indépendamment du modèle. Le chatbot est sans historique persistant à cette étape.

### Démarrage

Démarrer Axon, les bénéficiaires et les virements avant le chatbot.
Configurer OPENAI_API_KEY dans l'environnement du processus, jamais dans Git.
La clé doit être une nouvelle clé valide ; révoquer toute clé publiée dans un chat.
Modèle configurable par OPENAI_MODEL (défaut : gpt-4o-mini).

    java -XX:TieredStopAtLevel=1 -jar chat-bot-service/target/chat-bot-service-0.0.1-SNAPSHOT.jar

Sans clé, MCP reste utilisable ; POST /api/chat retourne 503.
Avec une clé, POST /api/chat envoie la question à OpenAI et les outils MCP
permettent au modèle de consulter les données métier. Les données utilisées
pour répondre peuvent donc être transmises au fournisseur OpenAI.

Swagger : http://localhost:8083/swagger-ui/index.html

### Captures

1. GET /api/chat/tools : deux serveurs et cinq outils de lecture.
2. POST /api/chat/tools/call :

       {"server":"beneficiary-service","tool":"listBeneficiaries","arguments":{}}

   Capture de la réponse MCP contenant les bénéficiaires.
3. Même endpoint :

       {"server":"transfer-service","tool":"listTransfers","arguments":{}}

   Capture de la réponse MCP contenant les virements.
4. Après configuration d'une nouvelle clé, POST /api/chat :

       {"message":"Liste les virements enregistrés et indique leur état."}

   Capture de la réponse générée par OpenAI.
5. Sans relancer les tests :

       cat work/mcp-tests.log
       tail -20 work/chat-tests.log

Le test HTTP MCP ne consomme aucun crédit OpenAI.
La génération avec OpenAI doit être validée séparément avec une clé configurée.

## Étape 4 : configuration, découverte et passerelle

Spring Cloud 2024.0.1 est associé à Spring Boot 3.4.3.
Les services consomment obligatoirement Config Server au démarrage
(spring.config.import sans optional). Config Server lit config-repo/ avec
le profil native ; le dossier est versionné dans ce dépôt Git.
Les changements de configuration nécessitent un redémarrage du service concerné.

OPENAI_API_KEY reste une variable d'environnement du chatbot : elle n'est pas
déplacée dans le dépôt de configuration et n'est pas exposée par Config Server.

### Ordre de démarrage désormais nécessaire

Exécuter les JAR depuis la racine du projet, dans des terminaux distincts :

1. docker --context default compose up -d axonserver
2. java -XX:TieredStopAtLevel=1 -Xmx256m -jar config-service/target/config-service-0.0.1-SNAPSHOT.jar
3. java -XX:TieredStopAtLevel=1 -Xmx256m -jar discovery-service/target/discovery-service-0.0.1-SNAPSHOT.jar
4. java -XX:TieredStopAtLevel=1 -Xmx256m -jar beneficiary-service/target/beneficiary-service-0.0.1-SNAPSHOT.jar
5. java -XX:TieredStopAtLevel=1 -Xmx256m -jar transfer-service/target/transfer-service-0.0.1-SNAPSHOT.jar
6. java -XX:TieredStopAtLevel=1 -Xmx256m -jar chat-bot-service/target/chat-bot-service-0.0.1-SNAPSHOT.jar
7. java -XX:TieredStopAtLevel=1 -Xmx256m -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar

Attendre le démarrage du Config Server, puis d'Eureka et des deux services MCP
avant le chatbot. Les commandes de lancement des étapes précédentes nécessitent
désormais ces dépendances. Ne pas relancer les instances déjà démarrées.

### Routes réactives

Gateway utilise WebFlux et le load balancer avec les noms enregistrés dans Eureka.
Aucune adresse fixe des services métier n'est inscrite dans les routes.

| Chemin | Destination Eureka |
|---|---|
| /api/beneficiaries et sous-chemins | lb://beneficiary-service |
| /api/transfers et sous-chemins | lb://transfer-service |
| /api/chat et sous-chemins | lb://chat-bot-service |

Les préfixes sont conservés. CORS autorise les frontends locaux sur 4200, 5173 et 3000.
Les URL directes des services restent disponibles pour Swagger et MCP.

### Vérification et captures

    python3 scripts/test-infrastructure.py

- http://localhost:9999/beneficiary-service/default : configuration distante.
- http://localhost:8081/actuator/info : configuration-source = config-server,
  preuve que le client a chargé la configuration centralisée.
- http://localhost:8761 : quatre applications UP (bénéficiaires, virements,
  chatbot et gateway). Le serveur Eureka ne s'enregistre pas lui-même.
- http://localhost:8888/api/beneficiaries : liste via Gateway.
- http://localhost:8888/api/transfers : liste via Gateway.
- http://localhost:8888/api/chat/tools : découverte MCP via Gateway.

Pour les captures de validation sans relancer :

    tail -20 work/infrastructure-build.log
    cat work/infrastructure-tests.log

Les tests HTTP vérifient les configurations effectives, les inscriptions Eureka,
l'égalité des lectures directes et via Gateway, le routage vers MCP et le préflight CORS.

## Frontend Angular

Le frontend standalone utilise Tailwind CSS et transmet toutes ses requêtes au proxy
Angular `/api`, redirigé vers `http://localhost:8888`. Démarrer les services backend
existants et la passerelle avant de lancer l’interface ; ne pas lancer de deuxième instance.

Depuis la racine du dépôt :

    cd frontend
    npm ci
    npm start

Ouvrir http://localhost:4200. Les pages sont accessibles depuis la navigation :
Bénéficiaires, Virements et Assistant. Pour compiler le frontend :

    cd frontend
    npm run build

Le chatbot utilise la configuration OpenAI du backend uniquement. Aucune clé ne doit
être ajoutée au frontend. Sans `OPENAI_API_KEY` côté service, l’API de conversation
répond 503 ; l’interface affiche l’erreur et ne fabrique pas de réponse. L’historique
du chat reste visuel dans la page : le backend reçoit chaque message indépendamment.

### Captures frontend pour le rapport

Enregistrer les captures dans `docs/captures/` :

1. `frontend-beneficiaires.png` — liste des bénéficiaires puis formulaire de création ouvert.
2. `frontend-beneficiaire-valide.png` — bénéficiaire créé, visible dans la liste et brièvement mis en évidence.
3. `frontend-virements.png` — liste avec badges d’état et filtre par bénéficiaire.
4. `frontend-virement-en-attente.png` — formulaire de virement et ligne créée en état « En attente ».
5. `frontend-transition-virement.png` — confirmation d’annulation ou état final, actions masquées.
6. `frontend-assistant.png` — question et réponse réelle du service, uniquement si OpenAI est configuré.
7. `frontend-assistant-indisponible.png` — à défaut, erreur 503/502 visible sans réponse simulée.
8. `frontend-mobile.png` — une des pages en largeur mobile, avec navigation et contrôles visibles.

## Étape 8 : Docker, CI et déploiement

La stack Docker complète et la procédure de déploiement sont documentées dans
[docs/DEVOPS.md](docs/DEVOPS.md). Les images Java utilisent le parent Maven à la
racine du dépôt ; le frontend de production est servi par Nginx sur le port 8080.

## Captures d'écran du rapport

Les captures fournies dans `screens.odt` sont conservées dans leur ordre d'origine
dans [`docs/captures/rapport/`](docs/captures/rapport/).

<details>
<summary>API et Swagger (captures 01 à 11)</summary>

![API et Swagger — capture 01](docs/captures/rapport/rapport-01.png)
![API et Swagger — capture 02](docs/captures/rapport/rapport-02.png)
![API et Swagger — capture 03](docs/captures/rapport/rapport-03.png)
![API et Swagger — capture 04](docs/captures/rapport/rapport-04.png)
![API et Swagger — capture 05](docs/captures/rapport/rapport-05.png)
![API et Swagger — capture 06](docs/captures/rapport/rapport-06.png)
![API et Swagger — capture 07](docs/captures/rapport/rapport-07.png)
![API et Swagger — capture 08](docs/captures/rapport/rapport-08.png)
![API et Swagger — capture 09](docs/captures/rapport/rapport-09.png)
![API et Swagger — capture 10](docs/captures/rapport/rapport-10.png)
![API et Swagger — capture 11](docs/captures/rapport/rapport-11.png)

</details>

<details>
<summary>Infrastructure (captures 12 à 14)</summary>

![Infrastructure — capture 12](docs/captures/rapport/rapport-12.png)
![Infrastructure — capture 13](docs/captures/rapport/rapport-13.png)
![Infrastructure — capture 14](docs/captures/rapport/rapport-14.png)

</details>

<details>
<summary>Interface Angular (captures 15 à 17)</summary>

![Interface bénéficiaires](docs/captures/rapport/rapport-15.png)
![Interface virements](docs/captures/rapport/rapport-16.png)
![Assistant](docs/captures/rapport/rapport-17.png)

</details>

<details>
<summary>GitHub Actions (captures 18 et 19)</summary>

![GitHub Actions — workflow](docs/captures/rapport/rapport-18.png)
![GitHub Actions — capture complémentaire](docs/captures/rapport/rapport-19.png)

</details>
