import json,base64,urllib.request,sys
S='/tmp/claude-0/s/864290648139/scratchpad';U='https://flipperengine-license.pages.dev';K=open(S+'/admin-key.txt').read().strip()
def post(p,b=None,h={'x-admin-key':K}):
    try:return json.load(urllib.request.urlopen(urllib.request.Request(U+p,None if b is None else json.dumps(b).encode(),{'content-type':'application/json','user-agent':'java-http-client/21',**h}),timeout=80))
    except urllib.error.HTTPError as e:return e.code,e.read()[:200]
if __name__=='__main__':
    if sys.argv[1]=='program':print(post('/api/admin/upload-program',{'version':'1.0.5','jar':base64.b64encode(open('/home/user/project/FlipperEngine/build/FlipperEngineV2.1-linux/FlipperEngineV2.1.jar','rb').read()).decode()}))
    elif sys.argv[1]=='users':print(post('/api/admin/users'))
    else:print(post('/api/admin/'+sys.argv[1],json.loads(sys.argv[2])))
