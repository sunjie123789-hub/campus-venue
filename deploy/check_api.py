import os
"""Run only on a freshly seeded disposable test schema."""
import requests, uuid, datetime
base='http://127.0.0.1:18438/api'
date=str(datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=8))).date()+datetime.timedelta(days=1))
def call(s,method,path,body=None,expect=200,**headers):
    r=s.request(method,base+path,json=body,headers=headers,timeout=10)
    assert r.status_code==expect,(path,r.status_code,r.text[:250])
    return r.json()
def login(name):
    s=requests.Session()
    s.trust_env=False
    s.headers['X-CSRF-TOKEN']=call(s,'GET','/auth/csrf')['token']
    call(s,'POST','/auth/login',dict(username=name,password=os.environ['CAMPUS_DEMO_PASSWORD']))
    s.headers['X-CSRF-TOKEN']=call(s,'GET','/auth/csrf')['token']
    return s
s=login('student02')
a=login('admin_all')
m=login('admin_study')
assert call(s,'GET','/venues?size=2&page=2')['total']==4
assert call(s,'GET','/venues?category=STUDY&keyword=自习')['total']==1
call(s,'GET','/venues?page=0',expect=400)
call(s,'GET','/admin/students',expect=403)
def slot(s,venue,h):
    return next(x['id'] for x in call(s,'GET',f'/venues/{venue}/slots?date={date}') if x['hourNo']==h and x['state']=='空闲')
def book(s,n,key=None,status=200):
    return call(s,'POST','/reservations',dict(slotId=n,purpose='学习'),status,**{'Idempotency-Key':str(key or uuid.uuid4())})
n=slot(s,2,14)
n2=slot(s,1,14)
k=uuid.uuid4()
r=book(s,n,k)
assert book(s,n,k)['id']==r['id']
book(s,n2,status=409)
path='/admin/reservations/'+r['id']+'/review'
f=dict(version=0,decision='APPROVE',contentVerified=True)
call(m,'POST',path,f,403)
call(a,'POST',path,f)
call(a,'POST',path,f,409)
assert call(s,'GET','/me/messages')[0]['body']=='审核通过'
call(s,'POST','/reservations/'+r['id']+'/cancel',dict(version=1))
r=book(s,n)
call(a,'POST','/admin/reservations/'+r['id']+'/review',dict(version=0,decision='REJECT',reason='演示驳回'))
assert len(call(s,'GET','/me/messages'))==2
for locked in [True,False]:
    call(a,'POST','/admin/maintenance/slot',dict(slotId=n,locked=locked,reason='检修'))
    if locked:book(s,n,status=409)
print('PASS: pagination, auth, idempotency, conflicts, approval, cancellation, rejection, messages, maintenance')
from concurrent.futures import ThreadPoolExecutor
def race(i):
    t=login('student%02d'%i)
    return t.post(base+'/reservations',json=dict(slotId=n,purpose='并发'),headers={'Idempotency-Key':str(uuid.uuid4())}).status_code
with ThreadPoolExecutor(8) as pool: results=list(pool.map(race,range(1,21)))
print(results)
assert results.count(200)==1 and results.count(409)==19
no="DEMO121"
code=call(a,"POST","/admin/students/"+no+"/activation-code")["code"]
new=requests.Session()
new.trust_env=False
new.headers["X-CSRF-TOKEN"]=call(new,"GET","/auth/csrf")["token"]
f=dict(username="newstudent",password=os.environ['CAMPUS_DEMO_PASSWORD'],studentNo=no,code=code)
call(new,"POST","/auth/register",f)
call(new,"POST","/auth/register",f,409)
t=login("newstudent")
call(a,"PUT","/admin/students/"+no+"/enabled",dict(enabled=False))
call(t,"GET","/me",expect=401)
assert call(s,"GET","/venues?size=100")["total"]==4
vid=call(a,"POST","/admin/venues",dict(name="Test Room",capacity=4,units=4,category="STUDY",location="B"))["id"]
assert call(s,"GET","/venues?size=100")["total"]==5
for _ in range(2):
    assert call(s,"GET","/venues/"+vid)["name"]=="Test Room"
call(a,"PUT","/admin/venues/"+vid+"/hours",dict(start=10,end=14))
assert len(call(s,"GET",f"/venues/{vid}/slots?date={date}"))==16
call(a,"PUT","/admin/venues/"+vid+"/enabled",dict(enabled=False))
call(s,"GET","/venues/"+vid,expect=404)
assert call(s,"GET","/venues?size=100")["total"]==4
print("PASS: activation, re-use denied, disable, new venue, adjusted hours, disabled detail")
call(s,'GET','/admin/audit-logs',expect=403)
call(m,'GET','/admin/audit-logs?venueId=2',expect=403)
assert all(x['venueId']!='2' for x in call(m,'GET','/admin/audit-logs')['items'])
call(a,'GET','/admin/audit-logs?from=2026-01-02&to=2026-01-01',expect=400)
call(a,'GET','/admin/audit-logs?size=101',expect=400)
logs=call(a,'GET','/admin/audit-logs?venueId=2&size=1')
assert logs['total']>=2 and len(logs['items'])==1
entry=logs['items'][0]
day=entry['createdAt'][:10]
q=f"venueId=2&actorId={entry['actorId']}&action={entry['action']}&from={day}&to={day}"
assert entry in call(a,'GET','/admin/audit-logs?'+q)['items']
assert call(a,'GET','/admin/audit-logs?venueId=2&size=1&page=2')['items'][0]['id']!=entry['id']
print('PASS: audit scope, dates, filters, pagination')
# Only on the disposable database initialized for this test.
policy=call(s,'GET','/booking-policy')
update={k:v for k,v in policy.items() if k!='version'}
update.update(expectedVersion=policy['version'],windowDays=5)
call(m,'PUT','/admin/policy',update,403)
assert call(a,'PUT','/admin/policy',update)['windowDays']==5
call(a,'PUT','/admin/policy',update,409)
today=datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=8)))
notices='/venues/2/announcements'
body=dict(title='Test',body='Test message',startsAt=(today-datetime.timedelta(hours=1)).isoformat(),endsAt=(today+datetime.timedelta(days=1)).isoformat())
call(m,'POST','/admin'+notices,body,403)
nid=call(a,'POST','/admin'+notices,body)['id']
assert any(x['id']==nid for x in call(s,'GET',notices))
call(a,'POST','/admin/announcements/'+nid+'/withdraw')
assert all(x['id']!=nid for x in call(s,'GET',notices))
holiday=str(today.date()+datetime.timedelta(days=3))
path='/admin/venues/2/holidays/'+holiday
call(a,'PUT',path,dict(closed=True))
assert not call(s,'GET','/venues/2/slots?date='+holiday)
call(a,'PUT',path,dict(reset=True))
assert call(s,'GET','/venues/2/slots?date='+holiday)
print('PASS: policy, announcements, holidays')

# 只在新的演示库中运行；本组用例不调用外部模型。
answer=call(s,'POST','/assistant/rules',dict(question='可以提前几天预约？',useModel=False))
assert '5天' in answer['answer']
turn=call(s,'POST','/assistant/turns',dict(text='后天上午十点自习',revision=0,useModel=False))
assert 1<=len(turn['candidates'])<=3,turn
choice=turn['candidates'][0]
draft=call(s,'POST','/assistant/drafts',dict(slotId=choice['slotId'],purpose='复习数学',revision=turn['revision']))
confirm='/assistant/drafts/'+draft['id']+'/confirm'
order=call(s,'POST',confirm)
assert order['id']==call(s,'POST',confirm)['id']
assert order['status']=='PENDING'
print('PASS: rules, recommendations, assistant draft and repeat confirmation')
for _ in range(6):
    export=a.get(base+'/admin/export',timeout=10)
    assert export.status_code==200 and export.content.startswith(b'PK'),export.status_code
blocked=a.get(base+'/admin/export',timeout=10)
assert blocked.status_code==429 and 1<=int(blocked.headers['Retry-After'])<=60
assert m.get(base+'/admin/export',timeout=10).status_code==200
print('PASS: Excel export, per-admin sliding window and Retry-After')
