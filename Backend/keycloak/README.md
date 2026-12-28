# Keycloak

- Port : 8180, realm `acturisk` (fichier `acturisk-realm.json`)
- Version utilisee : 26.3.1 (celle du cours)

## Lancement local
1. Copier `acturisk-realm.json` dans le dossier `data/import` de Keycloak (a creer).
2. Verifier `JAVA_HOME` : il doit designer le dossier du JDK, sans `\bin` a la fin.
   Sinon Keycloak affiche "java.exe does not exist".
3. Dans le dossier `bin` de Keycloak (PowerShell) :

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.19.10-hotspot"
.\kc.bat start-dev --http-port=8180 --import-realm
```

4. Console : http://localhost:8180 (compte administrateur cree au premier demarrage).

L'import est ignore si le realm existe deja. Apres une mise a jour de `acturisk-realm.json`, supprimer le realm
`acturisk` dans la console, recopier le fichier, puis relancer.

## Comptes de demonstration
Le mot de passe est identique au nom d'utilisateur. Ces comptes et le secret du client
servent uniquement au poste de developpement : ne jamais les reutiliser ailleurs.

| Utilisateur | Role |
| --- | --- |
| assure1, assure2 | ASSURE |
| gestionnaire1 | GESTIONNAIRE |
| actuaire1 | ACTUAIRE |
| admin1 | ADMIN |
