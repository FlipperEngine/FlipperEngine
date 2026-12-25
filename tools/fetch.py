"""Downloads Minecraft and Fabric jars (official servers only) into the current folder, for compiling the client."""
import json,urllib.request,os,sys,hashlib,concurrent.futures as cf
def g(u,p,sha=None):
    if os.path.exists(p) and (not sha or hashlib.sha1(open(p,'rb').read()).hexdigest()==sha):return p
    os.makedirs(os.path.dirname(p) or '.',exist_ok=True)
    for i in range(4):
        try:
            d=urllib.request.urlopen(u,timeout=60).read()
            if sha and hashlib.sha1(d).hexdigest()!=sha:raise Exception('sha '+u)
            open(p,'wb').write(d);return p
        except Exception as e:
            if i==3:raise
m=json.load(urllib.request.urlopen('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))
F='https://maven.fabricmc.net/'
def mv(c):
    a=c.split(':');return a[0].replace('.','/')+'/%s/%s/%s-%s.jar'%(a[1],a[2],a[1],a[2])
import re
ld=re.findall(r'<version>([\d.]+)</version>',urllib.request.urlopen(F+'net/fabricmc/fabric-loader/maven-metadata.xml').read().decode())[-1];print('loader',ld)
jobs=[]
for v in('1.21.1','1.21.11'):
    u=[x for x in m['versions'] if x['id']==v][0];j=json.load(open(g(u['url'],v+'/version.json')))
    c=j['downloads']['client'];jobs.append((c['url'],v+'/client.jar',c['sha1']));libs=[]
    for l in j['libraries']:
        r=l.get('rules');n=l['name']
        ok=not r or any(x['action']=='allow' and x.get('os',{}).get('name','linux')=='linux' for x in r)
        if ok and 'artifact' in l['downloads'] and 'arm' not in n and 'aarch' not in n:
            a=l['downloads']['artifact'];p='lib/'+a['path'];jobs.append((a['url'],p,a['sha1']));libs.append(p)
    lj=json.load(open(g(F+'net/fabricmc/fabric-loader/%s/fabric-loader-%s.json'%(ld,ld),'loader.json')))
    fl=[(x['name'],x['url']) for x in lj['libraries']['common']+lj['libraries']['client']]+[('net.fabricmc:fabric-loader:'+ld,F),('net.fabricmc:intermediary:'+v,F)]
    fp=[]
    for n,b in fl:p='lib/'+mv(n);jobs.append((b+mv(n),p,None));fp.append(p)
    libs=[p for p in libs if '/org/ow2/asm/' not in p]
    json.dump({'libs':libs,'fabric':fp,'assets':j['assetIndex'],'main':lj['mainClass']},open(v+'/info.json','w'))
jobs.append((F+'net/fabricmc/tiny-remapper/0.11.2/tiny-remapper-0.11.2-fat.jar','tr.jar',None))
with cf.ThreadPoolExecutor(12) as e:list(e.map(lambda x:g(*x),jobs))
