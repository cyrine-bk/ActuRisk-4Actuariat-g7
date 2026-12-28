# Etape 2 : communication asynchrone avec RabbitMQ

Un service publie un evenement et continue sans attendre. Exchange commun : `acturisk.events` (topic).

| Evenement | Publie par | Consomme par |
| --- | --- | --- |
| `contrat.active` | policy-service | billing, scoring |
| `contrat.resilie` | policy-service | **claim-service** : notification ; billing |
| `sinistre.approuve` | claim-service | billing, scoring |
| `cotisation.impayee` | billing | **policy-service** : contrat SUSPENDU |

Un evenement publie sans aucune file liee est perdu : c'est normal tant que le consommateur n'existe pas.

## Ou regarder dans le code
| Element | policy-service | claim-service |
| --- | --- | --- |
| Exchange, file, binding | `config/RabbitMQConfig` | `config/RabbitMQConfig` |
| Contenu des messages | `event/` | `event/` |
| Publication | `producer/ContratProducer` | `producer/SinistreProducer` |
| Consommation | `consumer/CotisationImpayeeConsumer` | `consumer/ContratResilieConsumer` |

## Choix par rapport a l'atelier
- Exchange topic nomme au lieu de l'exchange par defaut : plusieurs services peuvent s'abonner.
- Messages JSON au lieu de texte.
- Publication apres l'enregistrement en base (`AFTER_COMMIT`).
- 3 essais, puis file d'erreurs `.dlq`, pour eviter une boucle infinie.
- Limite connue : si RabbitMQ est arrete au moment de publier, l'operation reussit mais l'evenement est perdu
  (erreur dans les logs). La solution complete est l'outbox transactionnelle, vue en cours.

## Messages attendus des autres services
billing-service doit publier sur `acturisk.events`, cle `cotisation.impayee` :
```json
{ "idCotisation": 5, "idContrat": 1 }
```
billing-service recevra pour `sinistre.approuve` :
```json
{ "idSinistre": 1, "numeroSinistre": "SIN-3F9A1C2B", "idContrat": 1, "idAssure": "a1",
  "typeSoin": "DENTAIRE", "montant": 360.00, "dateIncident": "2026-12-10" }
```

## Demonstration
Demarrer PostgreSQL, RabbitMQ, Eureka, config-server, claim-service, policy-service, puis la gateway.
Interface RabbitMQ : http://localhost:15672 (guest / guest).

Pour voir tous les messages, creer une file `demo` (Queues), puis dans l'exchange `acturisk.events`
ajouter un binding vers `demo` avec la cle `#`.

| N | Action | Resultat attendu |
| --- | --- | --- |
| 1 | Activer un contrat | `contrat.active` dans `demo` |
| 2 | Declarer puis approuver un sinistre | `sinistre.approuve` dans `demo` |
| 3 | Exchange `acturisk.events` > Publish message, cle `cotisation.impayee`, JSON ci-dessus | Contrat SUSPENDU |
| 4 | Meme message avec `idContrat` 999 | Apres 3 essais, message dans `policy.cotisation-impayee.dlq` |
| 5 | Arreter claim-service, puis resilier le contrat | 1 message Ready dans `claim.contrat-resilie` |
| 6 | Redemarrer claim-service | NOTIFICATION dans sa console, file a 0 |

Supprimer la file `demo` apres la demonstration.

## Probleme rencontre : 503 alors que policy-service est demarre
Sur un PC avec des cartes VMware ou VPN, le service pouvait s'enregistrer dans Eureka avec une adresse
injoignable (169.254.x.x). Correction : `eureka.instance.ip-address=127.0.0.1` (maintenant dans `Backend/config-repo/application.properties`).
Valable seulement quand tout tourne sur le meme PC ; le profil `docker` utilise une autre valeur.

## Captures a faire
- [ ] Exchange `acturisk.events` et ses bindings
- [ ] Message Ready pendant l'arret de claim-service (etape 5), puis la notification (etape 6)
- [ ] Contrat SUSPENDU apres `cotisation.impayee`
- [ ] Message dans la file `.dlq`

Toutes les relations du projet : [06-relations.md](06-relations.md).
