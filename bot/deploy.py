# Puts the bot on Cloudflare: python3 deploy.py 1 (kicks) or 0 (only writes into the log what it would do).
# The token is not needed here: the secret DISCORD_TOKEN stays on Cloudflare. curl needs a Cloudflare token in the header.
import os,sys,json,subprocess
HERE=os.path.dirname(os.path.abspath(__file__))+'/'; os.chdir(HERE); G='1359534331038662766'
live=sys.argv[1]; ids=json.load(open('rooms.json')); APP='1586199181880463476'; SRC=HERE+'src/'
v={'LIVE':live,'GUILD':G,'ROOM':ids['do-not-message'],'CARD':ids['dnm'],'PEOPLE':ids['Members'],'CHAT':ids['general-chat'],'INVITE':'https://discord.gg/'+ids['invite'],'REVIEWS':ids['reviews'],'REVIEWCARD':ids['m:review'],'TICKETS':ids['c:Tickets'],'APP':APP,'STAFF':','.join(ids['roles'][n] for n in('Founder','Co-Founder','Manager','Admin','Moderator','Support')),'BUYERS':','.join(ids['roles'][n] for n in('Customer','Flipper+')),'PUBKEY':'ed33b3da3b39ac51150ff28ace6bd84ade03ffb0e615822d0482d7004e361630'}
A='https://api.cloudflare.com/client/v4/accounts/30d01bbd3326439840453603eb0bbf4c/workers/scripts/flipperbot'
c=lambda *a:json.loads(subprocess.run(['curl','-s',*a],capture_output=True,text=True).stdout or '{}')
m={'main_module':'index.js','compatibility_date':'2024-11-01','observability':{'enabled':True},'keep_bindings':['secret_text'],'bindings':[{'type':'plain_text','name':k,'text':t} for k,t in v.items()]+[{'type':'durable_object_namespace','name':'EYE','class_name':'Eye'}]}
old=c(A+'/settings')['result']
if not any(b['name']=='EYE' for b in old['bindings']): m['migrations']={'new_tag':'v1','new_sqlite_classes':['Eye']}
meta=json.dumps(m)
f=[]
for n in('index','trap','eye','desk','words'): f+=['-F',f'{n}.js=@{SRC}{n}.js;filename={n}.js;type=application/javascript+module']
f+=['-F',f'how-to-install.mp4=@{SRC}how-to-install.mp4;filename=how-to-install.mp4;type=application/octet-stream']
r=c('-X','PUT',A,'-F','metadata='+meta+';type=application/json',*f); print('upload',r['success'],r['errors'])
if not r['success']: raise SystemExit(1)
for n,me,p,b in(('address','POST','/subdomain',{'enabled':True,'previews_enabled':False}),('every minute','PUT','/schedules',[{'cron':'* * * * *'}])):
    r=c('-X',me,A+p,'-H','content-type: application/json','-d',json.dumps(b)); print(n,r['success'],r['errors'])
print(sorted(b['name'] for b in c(A+'/settings')['result']['bindings']))
