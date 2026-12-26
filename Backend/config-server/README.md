# config-server

Distribue la configuration aux microservices (Spring Cloud Config).

- Port : 8888 (aussi utilise par defaut par Jupyter Notebook : le fermer avant)
- Fichiers servis : `Backend/config-repo`

| URL | Role |
| --- | --- |
| http://localhost:8888/policy-service/default | Configuration locale de policy-service |
| http://localhost:8888/claim-service/docker | Configuration de claim-service dans Docker |
| http://localhost:8888/actuator/health | Sante |

## Lancement
Apres Eureka, avant policy-service et claim-service :

mvn spring-boot:run
