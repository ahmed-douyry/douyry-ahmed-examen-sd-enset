#!/usr/bin/env python3
"""Tests HTTP réels : lancer le service et Axon Server avant ce script."""
import json
import time
import urllib.request
import urllib.error

BASE = "http://localhost:8081"
def call(method, path, body=None):
    req = urllib.request.Request(BASE + path,
        data=json.dumps(body).encode() if body is not None else None,
        headers={"Content-Type": "application/json"}, method=method)
    try:
        response = urllib.request.urlopen(req, timeout=15)
    except urllib.error.HTTPError as error:
        response = error
    raw = response.read().decode()
    return response.status, json.loads(raw) if raw else None

valid = {"nom":"Douyry","prenom":"Ahmed","rib":"123456789012345678901234","typePersonne":"PHYSIQUE"}
status, created = call("POST", "/api/beneficiaries", valid)
assert status == 201, (status, created)
identifier = created["id"]
print("PASS création valide : HTTP 201, id =", identifier)
for _ in range(50):
    status, result = call("GET", "/api/beneficiaries/" + identifier)
    if status == 200:
        break
    time.sleep(.2)
assert status == 200 and result["rib"] == valid["rib"], (status, result)
print("PASS lecture de la projection : HTTP 200")
status, before = call("GET", "/api/beneficiaries")
assert status == 200
for rib in ["123", "000000000000000000000000", "12345678901234567890123A"]:
    status, result = call("POST", "/api/beneficiaries", {**valid, "rib":rib})
    assert status == 400 and result["error"] == "BUSINESS_RULE_VIOLATION", (status, result)
    print("PASS RIB refusé :", rib, "HTTP 400")
status, result = call("POST", "/api/beneficiaries", {**valid, "nom":""})
assert status == 400 and result["error"] == "VALIDATION_ERROR", (status, result)
print("PASS nom vide : HTTP 400")
status, result = call("POST", "/api/beneficiaries", {**valid, "typePersonne":"INCONNU"})
assert status == 400
print("PASS type inconnu : HTTP 400")
status, after = call("GET", "/api/beneficiaries")
assert status == 200 and len(before) == len(after)
print("PASS aucune projection supplémentaire après les commandes refusées")
status, result = call("GET", "/api/beneficiaries/inexistant")
assert status == 404, (status, result)
print("PASS identifiant absent : HTTP 404")
print("Tous les tests HTTP sont réussis.")
