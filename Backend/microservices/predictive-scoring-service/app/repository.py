"""Acces MongoDB : operations CRUD sur la collection `scorings`."""
from datetime import datetime, timezone
from typing import Optional

from bson import ObjectId

from app.database import scorings


def _to_dict(doc: dict) -> dict:
    doc["id"] = str(doc.pop("_id"))
    return doc


def _oid(value: str) -> Optional[ObjectId]:
    return ObjectId(value) if ObjectId.is_valid(value) else None


def create(data: dict, proprietaire: str) -> dict:
    now = datetime.now(timezone.utc)
    doc = {**data, "ownerId": proprietaire, "createdAt": now, "updatedAt": now}
    scorings().insert_one(doc)  # pymongo ajoute `_id` dans doc
    return _to_dict(doc)


def find_all(risk_level: Optional[str] = None, proprietaire: Optional[str] = None) -> list[dict]:
    query = {"riskLevel": risk_level} if risk_level else {}
    if proprietaire:
        query["ownerId"] = proprietaire
    return [_to_dict(d) for d in scorings().find(query).sort("createdAt", -1)]


def find_by_id(scoring_id: str) -> Optional[dict]:
    oid = _oid(scoring_id)
    if oid is None:
        return None
    doc = scorings().find_one({"_id": oid})
    return _to_dict(doc) if doc else None


def update(scoring_id: str, data: dict) -> Optional[dict]:
    oid = _oid(scoring_id)
    if oid is None:
        return None
    doc = scorings().find_one_and_update(
        {"_id": oid},
        {"$set": {**data, "updatedAt": datetime.now(timezone.utc)}},
        return_document=True,  # ReturnDocument.AFTER
    )
    return _to_dict(doc) if doc else None


def delete(scoring_id: str) -> bool:
    oid = _oid(scoring_id)
    if oid is None:
        return False
    return scorings().delete_one({"_id": oid}).deleted_count == 1
