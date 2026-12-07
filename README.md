# Examen systèmes distribués — Ahmed Douyry

## Étape 1 : bénéficiaires (CQRS / Event Sourcing)

Java 21, Maven, Spring Boot 3.4.3, Axon Framework 4.10.3.
Structure inspirée de https://github.com/Hafssa-MI/Event-Sourcing-CQRS-Spring-Axon.

Le parent Maven regroupe six modules. Seul beneficiary-service est implémenté
à cette étape. Les autres modules restent des squelettes.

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

La sécurité, la gateway, la découverte, MCP et les virements seront traités
dans les prochaines étapes. Les consoles actuelles servent au POC local.
