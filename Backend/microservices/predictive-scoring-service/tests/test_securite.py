"""python -m unittest  (sans Config Server, Eureka, Keycloak ni MongoDB)"""
import os
import time
import unittest
from types import SimpleNamespace
from unittest.mock import patch

os.environ["CONFIG_SERVER_ENABLED"] = "false"
os.environ["EUREKA_ENABLED"] = "false"
os.environ["RABBITMQ_ENABLED"] = "false"

import jwt
from cryptography.hazmat.primitives.asymmetric import rsa
from fastapi.testclient import TestClient

from app import config, security
from app.main import app

CLE = rsa.generate_private_key(public_exponent=65537, key_size=2048)
AUTRE_CLE = rsa.generate_private_key(public_exponent=65537, key_size=2048)
ID = "0" * 24
CORPS = {"insuredId": 1, "age": 52, "bmi": 27.5, "smoker": True, "chronicDiseases": 1,
         "claimsLastYear": 2, "basePremium": 1200}


def entete(sub="a1", role="ASSURE", cle=CLE, **claims):
    contenu = {"sub": sub, "iss": config.JWT_ISSUER, "exp": int(time.time()) + 60,
               "realm_access": {"roles": [role]}, **claims}
    return {"Authorization": "Bearer " + jwt.encode(contenu, cle, algorithm="RS256")}


class SecuriteTest(unittest.TestCase):

    def setUp(self):
        cles = SimpleNamespace(get_signing_key_from_jwt=lambda _: SimpleNamespace(key=CLE.public_key()))
        for p in (patch.object(security, "_cles", cles), patch("app.routers.scoring.repository")):
            self.repository = p.start()
            self.addCleanup(p.stop)
        self.client = TestClient(app)

    def statut(self, methode, chemin, **kw):
        return self.client.request(methode, "/api/scoring" + chemin, **kw).status_code

    def test_routes_publiques(self):
        for chemin in ("/health", "/info", "/v3/api-docs", "/swagger-ui"):
            self.assertEqual(200, self.client.get(chemin).status_code)

    def test_jeton_invalide(self):
        self.assertEqual(401, self.statut("GET", "/hello"))
        self.assertEqual(401, self.statut("GET", "/hello", headers=entete(cle=AUTRE_CLE)))
        self.assertEqual(401, self.statut("GET", "/hello", headers=entete(exp=int(time.time()) - 60)))
        self.assertEqual(401, self.statut("GET", "/hello", headers=entete(iss="http://ailleurs")))
        self.assertEqual(401, self.statut("GET", "/hello", headers={"Authorization": "Bearer abc.def.ghi"}))
        self.assertEqual(200, self.statut("GET", "/hello", headers=entete()))

    def test_role_insuffisant(self):
        self.assertEqual(403, self.statut("GET", "", headers=entete(role="GESTIONNAIRE")))
        self.assertEqual(403, self.statut("POST", "", json=CORPS, headers=entete(role="ADMIN")))

    def test_un_assure_ne_voit_que_ses_scorings(self):
        self.repository.find_all.return_value = []
        self.assertEqual(200, self.statut("GET", "", headers=entete()))
        self.repository.find_all.assert_called_with(None, "a1")
        self.assertEqual(200, self.statut("GET", "", headers=entete(role="ACTUAIRE")))
        self.repository.find_all.assert_called_with(None, None)

    def test_scoring_d_un_autre_assure(self):
        self.repository.find_by_id.return_value = {"id": ID, "ownerId": "a2"}
        for methode, corps in (("GET", None), ("PUT", CORPS), ("DELETE", None)):
            self.assertEqual(403, self.statut(methode, "/" + ID, json=corps, headers=entete()))
        self.repository.update.assert_not_called()
        self.repository.delete.assert_not_called()
        self.assertEqual(204, self.statut("DELETE", "/" + ID, headers=entete(sub="a2")))

    def test_le_proprietaire_vient_du_jeton(self):
        maintenant = "2026-12-26T00:00:00Z"
        self.repository.create.side_effect = lambda doc, _: {**doc, "id": ID, "createdAt": maintenant,
                                                              "updatedAt": maintenant}
        self.assertEqual(201, self.statut("POST", "", json=CORPS, headers=entete()))
        self.assertEqual("a1", self.repository.create.call_args.args[1])
        # Evaluation demandee par un gestionnaire depuis risk-service
        self.assertEqual(201, self.statut("POST", "", json=CORPS, headers=entete(sub="g1", role="GESTIONNAIRE")))


if __name__ == "__main__":
    unittest.main()
