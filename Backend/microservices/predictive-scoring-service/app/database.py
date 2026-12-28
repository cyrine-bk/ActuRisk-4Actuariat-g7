"""Connexion MongoDB (pymongo). La connexion est paresseuse : le service demarre meme si MongoDB est arrete."""
from pymongo import MongoClient
from pymongo.collection import Collection
from pymongo.database import Database

from app.config import MONGO_DB, MONGO_URI

# serverSelectionTimeoutMS court : si MongoDB est arrete, l'erreur arrive en 3 s (et non 30 s)
_client = MongoClient(MONGO_URI, serverSelectionTimeoutMS=3000)


def base() -> Database:
    return _client[MONGO_DB]


def scorings() -> Collection:
    """Collection `scorings` de la base `scoring_db`."""
    return base()["scorings"]
