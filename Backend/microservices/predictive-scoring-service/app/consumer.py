"""Consommateurs RabbitMQ (pika), dans un fil separe de l'API.

Memes regles que les services Java : files durables, 3 essais, puis file d'erreurs .dlq.
"""
import json
import threading
import time

import pika
from pika.exceptions import AMQPError

from app import config, donnees
from app.evaluation import recalculer
from app.risk_client import ProfilAbsent

EXCHANGE = "acturisk.events"
ESSAIS = 3


def _recalculer(id_assure: str) -> None:
    try:
        r = recalculer(id_assure)
        print(f"Score recalcule pour {id_assure} : {r['score']} ({r['niveau']})")
    except ProfilAbsent:
        print(f"Score non calcule pour {id_assure} : pas de profil de risque")


def sur_contrat(e: dict) -> None:
    donnees.enregistrer_contrat(e)
    print(f"Portefeuille : contrat {e['idContrat']} {e['statut']}")


def sur_sinistre(e: dict) -> None:
    nouveau = donnees.ajouter_sinistre(e["idAssure"], e["idSinistre"], float(e["montant"]), e["dateIncident"])
    print(f"Historique : sinistre {e['idSinistre']} {'ajoute' if nouveau else 'deja compte'}")
    _recalculer(e["idAssure"])


def sur_profil(e: dict) -> None:
    _recalculer(e["idAssure"])


# file -> (cles de routage, traitement)
FILES = {
    "scoring.contrats": (("contrat.active", "contrat.resilie"), sur_contrat),
    "scoring.sinistre-approuve": (("sinistre.approuve",), sur_sinistre),
    "scoring.profil-risque-modifie": (("profil-risque.modifie",), sur_profil),
}


def traiter(action, corps: bytes, attente: float = 1.0) -> bool:
    """True si le message est traite ; False apres 3 echecs."""
    for essai in range(1, ESSAIS + 1):
        try:
            action(json.loads(corps))
            return True
        except Exception as e:  # toute erreur mene a la file .dlq, jamais a l'arret du consommateur
            print(f"Echec {essai}/{ESSAIS} : {type(e).__name__} {e}")
            if essai < ESSAIS:
                time.sleep(attente)
    return False


def _ecouter() -> None:
    parametres = pika.ConnectionParameters(
        host=config.RABBITMQ_HOST, port=config.RABBITMQ_PORT, heartbeat=60,
        credentials=pika.PlainCredentials(config.RABBITMQ_USER, config.RABBITMQ_PASSWORD))
    connexion = pika.BlockingConnection(parametres)
    try:
        canal = connexion.channel()
        canal.basic_qos(prefetch_count=1)
        canal.exchange_declare(EXCHANGE, exchange_type="topic", durable=True)
        for file, (cles, action) in FILES.items():
            canal.queue_declare(f"{file}.dlq", durable=True)
            canal.queue_declare(file, durable=True, arguments={
                "x-dead-letter-exchange": "", "x-dead-letter-routing-key": f"{file}.dlq"})
            for cle in cles:
                canal.queue_bind(file, EXCHANGE, cle)

            def recevoir(ch, methode, _proprietes, corps, action=action):
                print(f"Evenement recu : {methode.routing_key} {corps.decode('utf-8', 'replace')}")
                if traiter(action, corps):
                    ch.basic_ack(methode.delivery_tag)
                else:
                    ch.basic_nack(methode.delivery_tag, requeue=False)

            canal.basic_consume(file, recevoir)
        print("RabbitMQ : consommateurs demarres")
        canal.start_consuming()
    finally:
        if connexion.is_open:
            connexion.close()


def _boucle() -> None:
    while True:
        try:
            _ecouter()
        except (AMQPError, OSError) as e:
            print(f"RabbitMQ injoignable, nouvel essai dans 5 s : {type(e).__name__}")
        time.sleep(5)


def demarrer() -> None:
    if config.RABBITMQ_ENABLED:
        threading.Thread(target=_boucle, name="rabbitmq", daemon=True).start()
