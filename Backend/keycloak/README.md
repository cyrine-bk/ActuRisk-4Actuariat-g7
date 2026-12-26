# keycloak

Realm `ActuRiskRealm` importe automatiquement par le conteneur Keycloak (`--import-realm`) :
voir `Backend/microservices/claim-service/docker-compose.yml`. Keycloak est configure UNE fois pour tout le projet ;
la verification des jetons est faite par la gateway.

- Console : http://localhost:8099 (admin / admin)
- Client `acturisk-client` (confidentiel, secret `acturisk-secret`, Direct access grants ON)
- Roles du realm : ASSURE, GESTIONNAIRE, ADMIN
- Utilisateurs (mot de passe 12345) : assure1 (ASSURE), gestionnaire1 (GESTIONNAIRE), admin1 (ADMIN, GESTIONNAIRE)
- Jeton : POST http://localhost:8099/realms/ActuRiskRealm/protocol/openid-connect/token (grant_type=password)
