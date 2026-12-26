# config-server

Serveur de configuration centralisee (Spring Cloud Config) du projet ActuRisk.

- Port : 8888
- Backend par defaut : `native` -> dossier `Backend/config-repo`
- Backend Git : `CONFIG_BACKEND=git` et `CONFIG_GIT_URI=https://github.com/<compte>/actu-risk-config`

| URL | Role |
| --- | --- |
| http://localhost:8888/claim-service/default | Configuration de claim-service (poste local) |
| http://localhost:8888/claim-service/docker | Configuration de claim-service (profil docker) |
| http://localhost:8888/claim-service-docker.properties | Meme chose en format texte |
| http://localhost:8888/actuator/health | Sante du serveur |

## Lancement
Lancer depuis ce dossier (le chemin `../config-repo/` est relatif) :

mvn spring-boot:run

Depuis IntelliJ, si le dossier de travail n'est pas `Backend/config-server`, definir la
variable d'environnement `CONFIG_NATIVE_PATH=file:C:/chemin/vers/Backend/config-repo/`.
