#!/usr/bin/env python3
"""Tests HTTP sur le service réel relié à Axon Server. Crée un virement de démonstration."""
import json
import time
import urllib.request
import urllib.error

BASE="http://localhost:8082"
def call(method,path,body=None):
    req=urllib.request.Request(BASE+path,
        data=json.dumps(body).encode() if body is not None else None,
        headers={"Content-Type":"application/json"},method=method)
    try:
        response=urllib.request.urlopen(req,timeout=20)
    except urllib.error.HTTPError as error:
        response=error
    raw=response.read().decode()
    return response.status,json.loads(raw) if raw else None

# Reprend un bénéficiaire existant pour la démonstration, sans modifier ce service.
with urllib.request.urlopen("http://localhost:8081/api/beneficiaries",timeout=15) as r:
    beneficiaries=json.load(r)
assert beneficiaries, "Créer au moins un bénéficiaire avant la démonstration."
beneficiary=beneficiaries[0]["id"]
valid={"beneficiaryId":beneficiary,"sourceRib":"123456789012345678901234",
       "amount":500,"description":"Virement de démonstration","type":"NORMAL"}
status,created=call("POST","/api/transfers",valid)
assert status==201 and created["status"]=="PENDING",(status,created)
identifier=created["id"]
print("PASS création : HTTP 201, PENDING, id =",identifier,flush=True)

def wait_status(expected):
    for _ in range(50):
        status,result=call("GET","/api/transfers/"+identifier)
        if status==200 and result["status"]==expected:
            return result
        time.sleep(.2)
    raise AssertionError((status,result))

wait_status("PENDING")
print("PASS projection de création : HTTP 200, PENDING",flush=True)
status,before=call("GET","/api/transfers")
assert status==200,(status,before)
for amount in [100,99.99,10000.01]:
    status,result=call("POST","/api/transfers",{**valid,"amount":amount})
    assert status==400 and result["error"]=="BUSINESS_RULE_VIOLATION",(status,result)
    print("PASS montant refusé :",amount,"HTTP 400,",result["message"],flush=True)
status,after=call("GET","/api/transfers")
assert status==200 and len(after)==len(before)
print("PASS aucune projection créée pour les montants refusés",flush=True)
status,result=call("PATCH","/api/transfers/"+identifier+"/status",{"status":"EXECUTED"})
assert status==200 and result["status"]=="EXECUTED",(status,result)
wait_status("EXECUTED")
print("PASS transition PENDING -> EXECUTED et projection actualisée",flush=True)
status,result=call("PATCH","/api/transfers/"+identifier+"/status",{"status":"CANCELED"})
assert status==400 and result["error"]=="BUSINESS_RULE_VIOLATION",(status,result)
assert wait_status("EXECUTED")["status"]=="EXECUTED"
print("PASS EXECUTED -> CANCELED refusé : HTTP 400, état conservé",flush=True)
status,result=call("GET","/api/transfers?beneficiaryId="+beneficiary)
assert status==200 and any(t["id"]==identifier for t in result)
assert all(t["beneficiaryId"]==beneficiary for t in result)
print("PASS filtre par bénéficiaire : HTTP 200",flush=True)
status,result=call("GET","/api/transfers/inexistant")
assert status==404,(status,result)
print("PASS virement absent : HTTP 404",flush=True)
print("Tous les tests HTTP des virements sont réussis.",flush=True)
