"""Ajoute ou met à jour le client public acturisk-frontend dans le realm local sans supprimer les données."""
import json
import os
from getpass import getpass
from pathlib import Path
from urllib.parse import urlencode
from urllib.request import Request, urlopen

realm = json.loads(Path(__file__).with_name("acturisk-realm.json").read_text(encoding="utf-8"))
client = next(c for c in realm["clients"] if c["clientId"] == "acturisk-frontend")
server = os.getenv("KEYCLOAK_URL", "http://localhost:8180")
credentials = urlencode({
    "grant_type": "password",
    "client_id": "admin-cli",
    "username": os.getenv("KEYCLOAK_ADMIN", "admin"),
    "password": os.getenv("KEYCLOAK_ADMIN_PASSWORD") or getpass("Mot de passe administrateur Keycloak : "),
}).encode()
with urlopen(server + "/realms/master/protocol/openid-connect/token", credentials, timeout=10) as response:
    token = json.load(response)["access_token"]

url = server + "/admin/realms/acturisk/clients"
headers = {"Authorization": "Bearer " + token, "Content-Type": "application/json"}
with urlopen(Request(url + "?clientId=" + client["clientId"], headers=headers), timeout=10) as response:
    existing = json.load(response)

if existing:
    current = existing[0]
    attrs = dict(current.get("attributes") or {})
    attrs.update(client.get("attributes") or {})
    updated = {
        **current,
        "enabled": client["enabled"],
        "publicClient": client["publicClient"],
        "standardFlowEnabled": client["standardFlowEnabled"],
        "implicitFlowEnabled": client["implicitFlowEnabled"],
        "directAccessGrantsEnabled": client["directAccessGrantsEnabled"],
        "redirectUris": client["redirectUris"],
        "webOrigins": client["webOrigins"],
        "attributes": attrs,
    }
    req = Request(f"{url}/{current['id']}", json.dumps(updated).encode(), headers, method="PUT")
    with urlopen(req, timeout=10):
        print("Client public acturisk-frontend mis à jour.")
else:
    with urlopen(Request(url, json.dumps(client).encode(), headers), timeout=10):
        print("Client public acturisk-frontend créé.")
