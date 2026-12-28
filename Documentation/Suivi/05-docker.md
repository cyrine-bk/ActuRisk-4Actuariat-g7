# Etape 5 : deploiement avec Docker Compose

`docker-compose.yml` (racine du depot) lance 16 conteneurs : une base par service (`billing-mysql`, `policy-postgres`,
`claim-postgres`, `risk-postgres`, `scoring-mongo`), rabbitmq, keycloak, config-server, eureka, gateway,
les cinq microservices et le frontend.

## Installer Docker Desktop
1. Dans PowerShell en administrateur : `wsl --install`, puis redemarrer le PC.
2. Installer Docker Desktop depuis https://www.docker.com/products/docker-desktop/
3. Choisir "Per-user installation" et **WSL 2**.
4. Le lancer et verifier : `docker compose version`

Si le moteur ne demarre pas alors que WSL est installe, l'hyperviseur est peut-etre desactive
(`hypervisorlaunchtype` sur `Off`, souvent a cause de VMware ou VirtualBox).
Si le disque est chiffre, noter d'abord la cle de recuperation BitLocker. Puis, en administrateur :
`bcdedit /set hypervisorlaunchtype auto`, et redemarrer.

WSL 2 active l'hyperviseur de Windows : VMware et VirtualBox peuvent devenir plus lents ou demander une mise a jour.
Prevoir 10 Go libres.

## Lancer
Arreter d'abord les services lances dans IntelliJ, le Keycloak local et Jupyter (memes ports).
Si MySQL, PostgreSQL, MongoDB, RabbitMQ ou Jupyter du PC restent allumes, copier `Backend/.env.example` en `.env`
a la racine et y changer les ports (par exemple `BILLING_DB_PORT=3307`, `RISK_DB_PORT=5433`, `MONGO_PORT=27018`,
`RABBITMQ_PORT=5673`, `RABBITMQ_UI_PORT=15673`, `CONFIG_SERVER_HOST_PORT=8889`).

```powershell
docker compose up --build -d
docker compose ps
```

La premiere construction dure plusieurs minutes. Au demarrage, la gateway peut repondre
"temporairement indisponible" pendant environ 30 s, le temps de lire Eureka. Attendre que tous les services soient `healthy` ou `running`.

| URL | Role |
| --- | --- |
| http://localhost:3000 | Frontend |
| http://localhost:8090/swagger-ui.html | Gateway |
| http://localhost:8761 | Eureka |
| http://localhost:8888/policy-service/docker | Config Server |
| http://localhost:8180 | Keycloak (admin / admin) |
| http://localhost:15672 | RabbitMQ (guest / guest) |
| localhost:5432, 5434, 5435 | PostgreSQL de risk, policy et claim (postgres / postgres) |
| localhost:3306 | MySQL (root, sans mot de passe) |
| localhost:27017 | MongoDB |

Postman fonctionne sans changement. Les bases sont vides au premier lancement.

| Commande | Effet |
| --- | --- |
| `docker compose logs -f claim-service` | Suivre un service |
| `docker compose up --build -d` | Reconstruire apres une modification du code |
| `docker compose down` | Tout arreter, les donnees restent |
| `docker compose down -v` | Tout arreter et **supprimer les donnees** |

## Choix
- Dockerfile en deux etapes : pas besoin de Maven sur le PC.
- `healthcheck` + `service_healthy` : un service attend que la base, RabbitMQ et le Config Server soient prets.
- Profil `docker` du Config Server : les adresses localhost deviennent les noms des conteneurs.
- Keycloak a deux adresses : `localhost:8180` (emetteur du jeton) et `keycloak:8180` (cles, dans le reseau Docker).
- Mots de passe modifiables dans `.env` a la racine (modele : `Backend/.env.example`), non versionne.
  Le mot de passe PostgreSQL n'est lu qu'a la creation du volume.

## Docker Hub et KillerCoda (atelier)
1. Mettre son compte dans `.env` : `DOCKERHUB_USER=mon-compte`
2. `docker login`, puis `docker compose build` et `docker compose push`
3. Sur KillerCoda : recuperer le depot Git (le Compose lit `config-repo` et `Backend/keycloak`),
   recreer `.env`, puis `docker compose pull` et `docker compose up -d --no-build`

## Demonstration
Rejouer le tableau de [04-keycloak.md](04-keycloak.md) avec Postman, puis celui de [02-rabbitmq.md](02-rabbitmq.md)
sur http://localhost:15672.

## Captures a faire
- [ ] `docker compose ps`
- [ ] Eureka avec les services dans Docker
- [ ] Un sinistre approuve via la gateway
- [ ] Images sur Docker Hub, Eureka sur KillerCoda
