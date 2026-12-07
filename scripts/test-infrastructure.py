#!/usr/bin/env python3
"""Vérifications HTTP de Config Server, Eureka et des routes Gateway."""
import json,time,urllib.request
def get(url):
 req=urllib.request.Request(url,headers={'Accept':'application/json'})
 with urllib.request.urlopen(req,timeout=15) as r:return json.load(r)
for service,port in [('beneficiary-service',8081),('transfer-service',8082),('chat-bot-service',8083),('gateway-service',8888),('discovery-service',8761)]:
 config=get(f'http://localhost:9999/{service}/default')
 sources=config['propertySources']
 assert any(str(s['source'].get('server.port'))==str(port) for s in sources),config
 info=get(f'http://localhost:{port}/actuator/info')
 assert info['application']['configuration-source']=='config-server',info
 print('PASS configuration centralisée chargée par',service,flush=True)
expected={'BENEFICIARY-SERVICE','TRANSFER-SERVICE','CHAT-BOT-SERVICE','GATEWAY-SERVICE'}
# Attendre la propagation normale du registre avant de vérifier le routage.
for _ in range(30):
 registry=get('http://localhost:8761/eureka/apps')['applications'].get('application',[])
 if isinstance(registry,dict):registry=[registry]
 names={app['name'] for app in registry}
 if expected<=names:break
 time.sleep(1)
assert expected<=names,names
for app in registry:
 if app['name'] in expected:
  instances=app['instance']
  if isinstance(instances,dict):instances=[instances]
  assert any(i['status']=='UP' for i in instances),app['name']
print('PASS Eureka : 4 services enregistrés UP',flush=True)
# Le client Gateway rafraîchit le registre toutes les 5 secondes.
time.sleep(6)
for route,port in [('beneficiaries',8081),('transfers',8082)]:
 direct=get(f'http://localhost:{port}/api/{route}')
 proxied=get(f'http://localhost:8888/api/{route}')
 assert proxied==direct,(route,proxied)
 print('PASS Gateway ->',route,': mêmes données que le service',flush=True)
tools=get('http://localhost:8888/api/chat/tools')
assert {t['server'] for t in tools}=={'beneficiary-service','transfer-service'}
print('PASS Gateway -> chatbot : outils MCP accessibles',flush=True)
req=urllib.request.Request('http://localhost:8888/api/transfers',method='OPTIONS',
 headers={'Origin':'http://localhost:4200','Access-Control-Request-Method':'POST','Access-Control-Request-Headers':'Content-Type'})
with urllib.request.urlopen(req,timeout=10) as response:
 assert response.headers.get('Access-Control-Allow-Origin')=='http://localhost:4200'
print('PASS CORS : frontend localhost:4200 autorisé',flush=True)
print('Tous les tests des services techniques sont réussis.',flush=True)
