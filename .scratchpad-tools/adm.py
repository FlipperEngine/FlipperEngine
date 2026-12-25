import json,urllib.request,sys
op=urllib.request.build_opener(urllib.request.ProxyHandler({}))
p=sys.argv[1];b=json.loads(sys.argv[2]) if len(sys.argv)>2 else None
r=op.open(urllib.request.Request('http://127.0.0.1:8789/api/admin/'+p,None if b is None else json.dumps(b).encode(),{'content-type':'application/json','x-admin-key':'test-admin'}),timeout=60);print(r.read().decode()[:400])
