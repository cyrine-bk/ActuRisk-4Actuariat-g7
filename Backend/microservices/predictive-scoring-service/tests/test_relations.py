"""Devis (appel a risk-service) et traitement des evenements, sans aucun service externe."""
import json
import unittest
from datetime import date
from unittest.mock import patch

from tests.test_securite import CLE, SimpleNamespace, entete, app, security, TestClient

from app import consumer, evaluation
from app.risk_client import ProfilAbsent, ServiceIndisponible

PROFIL = {"dateNaissance": f"{date.today().year - 50}-01-01", "tailleCm": 170, "poidsKg": 90.0,
          "fumeur": True, "niveauActivite": "FAIBLE"}


class DevisTest(unittest.TestCase):

    def setUp(self):
        cles = SimpleNamespace(get_signing_key_from_jwt=lambda _: SimpleNamespace(key=CLE.public_key()))
        p1, p2, p3 = (patch.object(security, "_cles", cles), patch.object(evaluation, "profil_risque", return_value=PROFIL),
                      patch("app.donnees.base"))
        p1.start(); self.profil = p2.start(); base = p3.start()
        for p in (p1, p2, p3):
            self.addCleanup(p.stop)
        collection = base.return_value.__getitem__.return_value
        collection.find_one.return_value = {"sinistres": [{"id": 1, "date": date.today().isoformat()},
                                                          {"id": 2, "date": "2001-01-01"}]}
        collection.insert_one.side_effect = lambda d: d.update(_id="d1")
        self.client = TestClient(app)

    def devis(self, tete, **corps):
        return self.client.post("/api/scoring/devis", headers=tete, json={"idFormule": 1, "primeDeBase": 45, **corps})

    def test_calcul(self):
        # 10 + age 15 + IMC 15 + tabac 20 + activite 5 + 1 sinistre recent 5 = 70
        r = self.devis(entete(), idAssure="un-autre")
        self.assertEqual(201, r.status_code)
        self.assertEqual((0.7, 76.5, "HIGH", "a1"), tuple(r.json()[c] for c in ("scoreUtilise", "primeAjustee", "niveau", "idAssure")))
        self.profil.assert_called_with("a1")

    def test_gestionnaire_precise_l_assure(self):
        self.assertEqual(400, self.devis(entete("g", "GESTIONNAIRE")).status_code)
        self.assertEqual("a9", self.devis(entete("g", "GESTIONNAIRE"), idAssure="a9").json()["idAssure"])

    def test_erreurs(self):
        self.profil.side_effect = ProfilAbsent()
        self.assertEqual(422, self.devis(entete()).status_code)
        self.profil.side_effect = ServiceIndisponible()
        self.assertEqual(503, self.devis(entete()).status_code)

    def test_donnees_d_un_autre(self):
        for chemin in ("scores/a2", "historique/a2", "portefeuille"):
            self.assertEqual(403, self.client.get("/api/scoring/" + chemin, headers=entete()).status_code)


class ConsumerTest(unittest.TestCase):

    def test_trois_essais_puis_abandon(self):
        appels = []

        def echoue(e):
            appels.append(e)
            raise ValueError("test")
        self.assertFalse(consumer.traiter(echoue, b"{}", attente=0))
        self.assertEqual(3, len(appels))
        self.assertFalse(consumer.traiter(echoue, b"pas du json", attente=0))

    def test_sinistre_met_a_jour_l_historique_puis_le_score(self):
        corps = json.dumps({"idSinistre": 5, "idAssure": "a1", "montant": 360.0, "dateIncident": "2026-12-10"}).encode()
        with patch("app.donnees.ajouter_sinistre", return_value=True) as ajouter, patch.object(consumer, "recalculer") as calcul:
            self.assertTrue(consumer.traiter(consumer.sur_sinistre, corps))
            ajouter.assert_called_once_with("a1", 5, 360.0, "2026-12-10")
            calcul.side_effect = ProfilAbsent()
            self.assertTrue(consumer.traiter(consumer.sur_sinistre, corps))


if __name__ == "__main__":
    unittest.main()
