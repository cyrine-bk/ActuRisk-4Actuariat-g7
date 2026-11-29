"""Configuration par variables d'environnement."""
import os

PORT = int(os.getenv("PORT", "8085"))
MONGO_URI = os.getenv("MONGO_URI", "mongodb://localhost:27017")
MONGO_DB = os.getenv("MONGO_DB", "scoring_db")
