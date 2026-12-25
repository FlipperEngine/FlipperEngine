import json,urllib.request,sys
S='/tmp/claude-0/s/864290648139/scratchpad/ihome3/.flipperengine/'
op=urllib.request.build_opener(urllib.request.ProxyHandler({}))
def P(p,b):return op.open(urllib.request.Request('http://127.0.0.1:8789'+p,json.dumps(b).encode(),{'content-type':'application/json'}),timeout=60)
D=open(S+'device').read().strip();s=open(S+'session').read().split('\n')[1]
t=json.load(P('/api/login',{'session':s,'device':D}))['token'];r=P('/api/client',{'token':t,'device':D,'version':'1.21.1'});g=r.headers['x-game']
if sys.argv[1]=='show':print(json.load(P('/api/config/load',{'token':g,'code':sys.argv[2]})).get('data'))
else:print(json.load(P('/api/config/save',{'token':g,'data':sys.argv[1].replace('|','\n').replace(';','\t')}))['code'])
