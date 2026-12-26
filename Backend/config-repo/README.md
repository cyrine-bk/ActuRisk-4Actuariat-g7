# config-repo : depot de configuration ActuRisk

Fichiers lus par le Config Server (`Backend/config-server`).

| Fichier | Lu par |
| --- | --- |
| `application.properties` | tous les clients |
| `application-docker.properties` | tous les clients, profil docker |
| `claim-service.properties` | claim-service |
| `claim-service-docker.properties` | claim-service, profil docker (plus prioritaire) |

Le nom du fichier doit etre EXACTEMENT `spring.application.name` du client.
Pour un depot Git : copier ce dossier dans un depot `actu-risk-config` (branche `main`) et
lancer le Config Server avec `CONFIG_BACKEND=git CONFIG_GIT_URI=https://github.com/<compte>/actu-risk-config`.
Pas de caracteres accentues dans les .properties (lus en ISO-8859-1).
