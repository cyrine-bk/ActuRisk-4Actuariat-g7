# ActuRisk · Espace risque

Interface React, TypeScript, Vite et Material UI. Le thème et les composants de mise en page proviennent de [Minimal Dashboard 3.0.0](https://github.com/minimal-ui-kit/material-kit-react) sous [licence MIT](LICENSE.md).

## Démarrage avec Docker (recommandé)

Depuis la racine du dépôt, toute la stack (frontend Nginx sur le port `3000`, Gateway, Keycloak, Eureka, Config Server, RabbitMQ, microservices et bases) se lance avec :

```sh
docker compose up -d --build
docker compose ps
```

Ouvrir **[http://localhost:3000](http://localhost:3000)**. Nginx sert le bundle compilé, redirige les routes React Router vers `index.html` et proxifie `/api/` vers `http://gateway:8090`. La variable de build `VITE_KEYCLOAK_URL` vaut `http://localhost:8180` par défaut (configurable dans [docker-compose.yml](../docker-compose.yml) sans stocker de secret dans l’image).

## Démarrage local (développement Vite)

Si le backend tourne déjà (`docker compose up -d --build` sans avoir besoin de relancer `frontend`) :

```sh
cd Frontend
npm ci
npm run dev
```

Ouvrir **[http://localhost:5173](http://localhost:5173)**. En développement et en prévisualisation (`npm run preview`), Vite transmet `/api` à la Gateway sur le port `8090`.

Si le realm Keycloak existait avant l’ajout/mise à jour du client `acturisk-frontend` (qui autorise `http://localhost:5173/*` et `http://localhost:3000/*`), exécuter une fois depuis la racine (mot de passe `admin` par défaut) :

```sh
python3 Backend/keycloak/add-frontend.py
```

Keycloak JS utilise le flux Authorization Code avec PKCE S256 (aucun secret client dans le frontend). Les jetons restent en mémoire et Axios renouvelle le jeton avant expiration via `/api`.

## Comptes et autorisations

Les [comptes locaux](../Backend/keycloak/README.md) utilisent leur nom comme mot de passe en local.

| Compte | Actions proposées |
| --- | --- |
| `assure1`, `assure2` | Gérer son propre profil, calculer son score, souscrire un contrat, déclarer et suivre ses sinistres, payer ses cotisations. |
| `gestionnaire1` | Gérer les profils des assurés, calculer les scores, créer ou activer un contrat, examiner et approuver les sinistres, suivre les cotisations et détecter les impayés. |
| `actuaire1` | Consulter les profils, calculer les scores, gérer les paramètres de risque et les formules d’assurance. |
| `admin1` | Accéder au tableau de bord sans données métier. Le rôle technique ADMIN seul ne donne aucun droit dans Risk Service. |

Les menus et les routes utilisent les mêmes droits dans [src/access.ts](src/access.ts). Un accès direct à une page interdite renvoie à l’accueil. Les services contrôlent chaque requête. Seul l’actuaire voit la page des paramètres de risque, même si les services autorisent aussi leur lecture à d’autres rôles.

En cas de cumul de rôles, les fonctions internes de gestionnaire et d’actuaire se combinent et priment sur l’espace personnel. Le rôle ADMIN n’ajoute aucun droit métier.

## Identification des assurés

Les noms proviennent de la dernière connexion de l’assuré à l’application. Le prénom et le nom sont affichés en priorité, puis le nom d’utilisateur. Les homonymes sont distingués par leur nom d’utilisateur. Les références métier des anciens dossiers restent visibles. Si un dossier lié à Keycloak n’a pas encore de nom, le numéro du profil permet de le sélectionner.

La recherche par nom ou nom d’utilisateur conserve l’identifiant du dossier pour toutes les opérations. Lors de la création d’un profil, le gestionnaire peut sélectionner un assuré déjà connecté sans profil ou saisir une référence métier existante.

## Gestion des assurances

### Formules et paramètres

Dans « Formules d'assurance », l’actuaire peut créer une formule, modifier ses garanties et supprimer une formule inutilisée. La suppression d’un paramètre de risque le désactive. Le modèle prédictif actuel applique ses propres règles.

### Contrats

Dans « Mes contrats », l’assuré choisit une formule et une date de début pour souscrire un contrat. Dans « Gestion des contrats », le gestionnaire peut choisir un assuré et créer un contrat pour lui. Il sélectionne ensuite le contrat en brouillon et clique sur « Activer le contrat ».

### Sinistres

L’assuré clique sur « Déclarer un sinistre », sélectionne son contrat actif et un soin couvert, puis renseigne la date, le montant réclamé et la description.

Le gestionnaire retrouve les sinistres déclarés ou en étude dans « Sinistres en attente ». Un profil de risque doit exister pour suivre l’approbation. Après confirmation, la page actualise le nombre de sinistres approuvés et propose de recalculer le risque. Si la mise à jour tarde, cliquer sur « Actualiser le profil ».

L’historique présente les sinistres approuvés, rejetés ou payés et le montant approuvé lorsqu’il est disponible. L’assuré voit ses propres sinistres. Le gestionnaire voit tous les dossiers.

Le compteur du profil est cumulatif. Le score utilise les sinistres des douze derniers mois et leur contribution est plafonnée à trois sinistres. Une approbation peut donc augmenter le compteur sans modifier le score.

### Cotisations et paiements

Les cotisations sont créées par billing-service à l’activation d’un contrat. Dans « Mes cotisations », l’assuré paie ses échéances et retrouve ses paiements et ses remboursements de sinistres. Dans « Cotisations et paiements », le gestionnaire suit tous les assurés et lance la détection des impayés, qui suspend les contrats actifs concernés.
