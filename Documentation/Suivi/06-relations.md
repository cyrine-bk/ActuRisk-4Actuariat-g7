# Etape 6 : toutes les relations entre les services

Un seul RabbitMQ, un seul exchange `acturisk.events` (topic). Chaque consommateur a sa file et sa file d'erreurs `.dlq`.

## Synchrones
| Appel | Outil | But |
| --- | --- | --- |
| claim -> policy : `GET /api/contrats/{id}` | OpenFeign | contrat actif, taux de couverture |
| policy -> scoring : `POST /api/scoring/devis` | OpenFeign | prime ajustee et score |
| scoring -> risk : `GET /api/risk-profiles/{idAssure}` | httpx | age, IMC, tabac, activite |
| risk -> scoring : `POST /api/scoring` | OpenFeign + Circuit Breaker | evaluation demandee depuis le frontend (`POST /api/risk-profiles/{idAssure}/score`) |

L'adresse vient toujours d'Eureka. scoring utilise son propre compte Keycloak (Client Credentials, role SERVICE),
car un evenement RabbitMQ n'a pas d'utilisateur connecte.

## Asynchrones
| Evenement | Publie par | Consomme par (file) |
| --- | --- | --- |
| `contrat.active` | policy | billing : 12 cotisations ou jusqu'a dateFin (`billing.contrats`) ; scoring : portefeuille (`scoring.contrats`) |
| `contrat.resilie` | policy | billing : cotisations annulees ; scoring : portefeuille ; claim : notification (`claim.contrat-resilie`) |
| `sinistre.approuve` | claim | billing : remboursement (`billing.sinistre-approuve`) ; scoring : historique et score (`scoring.sinistre-approuve`) ; risk : nombre de sinistres du profil (`risk.sinistre-approuve`) |
| `cotisation.impayee` | billing | policy : contrat SUSPENDU (`policy.cotisation-impayee`) |
| `profil-risque.modifie` | risk | scoring : score recalcule (`scoring.profil-risque-modifie`) |

Un message recu deux fois est sans effet : une cotisation par contrat et par mois, un remboursement par sinistre.
Impayes : detection chaque jour a 6 h, ou tout de suite avec `POST /api/cotisations/detecter-impayes`.

## Demonstration (dossier Postman "1 - Relations entre les services")
| N | Utilisateur | Action | Resultat attendu |
| --- | --- | --- | --- |
| 1 | assure1 | Creer un contrat sans profil de risque | 422 |
| 2 | assure1 | Creer son profil (fumeur) | 201, puis score 0.5 calcule |
| 3 | assure1 | Creer un contrat | 201, prime 67.50 au lieu de 45 |
| 4 | gestionnaire1 | Activer le contrat | 12 cotisations dans billing |
| 5 | assure1 | Payer une cotisation | 201 |
| 6 | assure1 puis gestionnaire1 | Declarer puis approuver un sinistre de 450 | remboursement de 360, historique a 1 |
| 7 | assure1 | Modifier son profil (non fumeur) | score recalcule |
| 8 | gestionnaire1 | Cotisation en retard, puis detecter les impayes | contrat SUSPENDU |
| 9 | gestionnaire1 | Resilier | cotisations restantes ANNULEE |

## Limites
- Deux calculs coexistent : le devis d'un contrat (policy) tient compte de l'activite physique ; l'evaluation du frontend (risk)
  tient compte des maladies chroniques saisies. Les deux scores d'un meme assure peuvent donc differer.
- Le scoring utilise des regles fixes : le score est recalcule, mais il n'y a pas de modele a reentrainer.
- Les parametres de risque de l'actuaire ne sont pas encore utilises dans le calcul du score.
- RabbitMQ arrete au moment de publier : l'evenement est perdu (erreur dans les logs).
