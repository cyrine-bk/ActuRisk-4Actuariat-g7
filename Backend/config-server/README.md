# config-server

Serveur de configuration centralisee (Spring Cloud Config Server) d'ActuRisk.

- Port : `8888`
- Mode : `native` (depot local `config-repo/`)
- Independant d'Eureka (demarre avant Eureka et les clients pour eviter toute dependance circulaire)

## Endpoints utiles

| URL | Role |
| --- | --- |
| `http://localhost:8888/actuator/health` | Sante du serveur de configuration |
| `http://localhost:8888/application/default` | Proprietes partagees (profil par defaut) |
| `http://localhost:8888/risk-service/default` | Configuration de `risk-service` (local) |
| `http://localhost:8888/risk-service/docker` | Configuration de `risk-service` (Docker) |
| `http://localhost:8888/gateway/default` | Routes et configuration de la Gateway |

## Lancement

Depuis la racine du depot :

```bash
mvn -f Backend/config-server/pom.xml spring-boot:run
```
