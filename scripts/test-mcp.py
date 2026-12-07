#!/usr/bin/env python3
"""Découverte et appels MCP réels, sans appel au modèle OpenAI."""
import json,urllib.request,urllib.error
BASE="http://localhost:8083/api/chat"
def call(path,body=None):
    req=urllib.request.Request(BASE+path,data=json.dumps(body).encode() if body is not None else None,
        headers={"Content-Type":"application/json"})
    with urllib.request.urlopen(req,timeout=30) as r:
        return json.load(r)
servers=call("/tools")
expected={"beneficiary-service":{"listBeneficiaries","getBeneficiaryById"},
          "transfer-service":{"listTransfers","getTransferById","getTransfersByBeneficiary"}}
for server in servers:
    assert {t["name"] for t in server["tools"]}==expected[server["server"]],server
assert {s["server"] for s in servers}==set(expected)
print("PASS découverte MCP : 2 serveurs, 5 outils de lecture",flush=True)
def tool(server,name,args={}):
    result=call("/tools/call",{"server":server,"tool":name,"arguments":args})
    assert not result.get("isError"),result
    print("PASS appel MCP :",server,name,flush=True)
    return json.loads(next(c["text"] for c in result["content"] if c["type"]=="text"))
beneficiaries=tool("beneficiary-service","listBeneficiaries")
assert beneficiaries,"Un bénéficiaire est nécessaire pour la démonstration."
beneficiary=tool("beneficiary-service","getBeneficiaryById",{"id":beneficiaries[0]["id"]})
assert beneficiary["id"]==beneficiaries[0]["id"]
transfers=tool("transfer-service","listTransfers")
assert transfers,"Un virement est nécessaire pour la démonstration."
transfer=tool("transfer-service","getTransferById",{"id":transfers[0]["id"]})
assert transfer["id"]==transfers[0]["id"]
filtered=tool("transfer-service","getTransfersByBeneficiary",{"beneficiaryId":transfer["beneficiaryId"]})
assert any(t["id"]==transfer["id"] for t in filtered)
print("MCP validé. La génération OpenAI nécessite une clé configurée séparément.",flush=True)
