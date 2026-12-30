<script setup lang="ts">
import Assistant from './Assistant.vue'
import {ref,computed,onMounted} from 'vue'
const me=ref<any>(),admin=computed(()=>me.value?.role==='ADMIN')
const menu=computed(()=>admin.value?['预约审核','时段管理','场馆管理','数据统计','操作日志','公告管理','节假日',...(me.value.grants.includes('POLICY_EDIT')?['预约规则']:[]),...(me.value.grants.includes('STUDENT_MANAGE')?['学生管理']:[])]:['场馆预约','我的预约','站内消息','预约助手'])
const tab=ref(''),login=ref({username:'',password:'',studentNo:'',code:''}),register=ref(false),tip=ref(''),busy=ref(false),fold=ref(false)
const venues=ref<any[]>([]),slots=ref<any[]>([]),rows=ref<any[]>([]),chosen=ref<any>(),venue=ref(''),hour=ref(14),keyword=ref(''),purpose=ref(''),query=ref(''),filter=ref(''),page=ref(1),total=ref(0),dateFilter=ref(''),endFilter=ref(''),vf=ref('')
const status:any={PENDING:'待审核',APPROVED:'审核通过',REJECTED:'审核驳回',CANCELLED:'已取消'}
const day=(i:number)=>new Date(Date.now()+28800000+86400000*i).toISOString().slice(0,10)
const policy=ref<any>({windowDays:7}),draft=ref<any>({})
const dates=computed(()=>Array.from({length:policy.value.windowDays},(_,i)=>day(i))),date=ref(day(1)),pad=(n:number)=>String(n).padStart(2,'0')
const hours=computed(()=>[...new Set(slots.value.map(x=>x.hourNo))]),current=computed(()=>venues.value.find(x=>x.id===venue.value))
const time=(n:number)=>pad(n)+':00–'+pad(n+1)+':00'
const label=(s:string)=>s?.slice(0,16).replace('T',' ')
const free=(n:number)=>slots.value.filter(x=>x.hourNo===n&&x.state==='空闲').length
const isOrder=computed(()=>['预约审核','我的预约'].includes(tab.value))
let csrf='',timer:any,key='',signature=''
function flash(t:string){tip.value=t;clearTimeout(timer);timer=setTimeout(()=>tip.value='',4500)}
async function api(p:string,method='GET',body?:any,extra={}){
 if(method!=='GET'&&!csrf)csrf=(await api('/auth/csrf')).token
 const res=await fetch('/api'+p,{method,headers:{'Content-Type':'application/json','X-CSRF-TOKEN':csrf,...extra},body:body?JSON.stringify(body):undefined})
 const data=await res.json().catch(()=>({}))
 if(!res.ok){if(res.status===401){me.value=null;csrf=''}if(res.status===403)csrf=''
 throw Object.assign(Error(data.message||'请求失败，请检查服务和数据库连接'),{status:res.status})}
 return data
}
async function run(fn:()=>Promise<any>){
 if(busy.value)return
 busy.value=true
 try{await fn()}catch(e:any){flash(e.message)}finally{busy.value=false}
}
async function enter(){
 if(register.value){await api('/auth/register','POST',login.value);register.value=false;login.value.password='';flash('激活成功，请登录');return}
 me.value=await api('/auth/login','POST',{username:login.value.username,password:login.value.password})
 csrf='';login.value.password='';await go(menu.value[0])
}
async function leave(){await api('/auth/logout','POST');location.reload()}
async function loadVenues(){
 venues.value=admin.value?await api('/admin/venues'):(await api('/venues?size=100&keyword='+encodeURIComponent(keyword.value))).items
 if(!current.value)venue.value=venues.value[0]?.id||''
}
const notices=ref<any[]>([]),special=ref<any[]>([])
const blank=()=>({id:'',title:'',body:'',startsAt:day(0)+'T00:00',endsAt:day(7)+'T00:00'})
const notice=ref(blank()),holiday=ref({date:day(1),closed:true,openHour:8,closeHour:21})
async function refreshSettings(){
 notices.value=[];special.value=[];notice.value=blank()
 if(!venue.value)return
 const path='/admin/venues/'+venue.value
 if(tab.value==='节假日')special.value=(await api(path+'/rules')).filter((x:any)=>x.specialDate)
 else notices.value=await api(path+'/announcements')
}
async function saveNotice(){
 const {id,title,body,startsAt,endsAt}=notice.value
 const stamp=(v:string)=>v.slice(0,16)+':00+08:00'
 await api(id?'/admin/announcements/'+id:'/admin/venues/'+venue.value+'/announcements',id?'PUT':'POST',
 {title,body,startsAt:stamp(startsAt),endsAt:stamp(endsAt)})
 await refreshSettings();flash('公告已保存')
}
async function withdraw(id:string){
 if(!confirm('确认撤回这条公告？'))return
 await api('/admin/announcements/'+id+'/withdraw','POST')
 await refreshSettings()
}
async function saveDay(resetDate=''){
 const {date,closed,openHour,closeHour}=holiday.value
 if(!confirm('确认更新 '+(resetDate||date)+' 的开放安排？'))return
 await api('/admin/venues/'+venue.value+'/holidays/'+(resetDate||date),'PUT',resetDate?{reset:true}:{closed,openHour,closeHour})
 await refreshSettings();flash('开放安排已更新')
}
async function savePolicy(){
 if(!confirm('发布后全校新预约将使用此规则，确认发布？'))return
 const {version,...values}=draft.value
 policy.value=await api('/admin/policy','PUT',{...values,expectedVersion:version})
 draft.value={...policy.value};flash('规则已发布')
}
async function calendar(){
 notices.value=[]
 if(!admin.value && venue.value)notices.value=await api('/venues/'+venue.value+'/announcements')
 slots.value=[];chosen.value=null
 if(venue.value)slots.value=await api((admin.value?'/admin':'')+'/venues/'+venue.value+'/slots?date='+date.value)
 if(!hours.value.includes(hour.value))hour.value=hours.value[0]
}
function reservationFilters(){
 const q=new URLSearchParams()
 if(filter.value)q.set('status',filter.value)
 if(vf.value)q.set('venueId',vf.value)
 if(dateFilter.value)q.set('from',dateFilter.value)
 if(endFilter.value)q.set('to',endFilter.value)
 if(dateFilter.value&&endFilter.value&&dateFilter.value>endFilter.value)throw Error('开始日期不能晚于结束日期')
 return q
}
async function exportOrders(){
 const response=await fetch('/api/admin/export?'+reservationFilters())
 if(!response.ok){
  if(response.status===401){me.value=null;csrf=''}
  throw Error((await response.json().catch(()=>({}))).message||'导出失败，请稍后重试')
 }
 const url=URL.createObjectURL(await response.blob())
 const link=document.createElement('a')
 link.href=url;link.download='预约记录-'+day(0)+'.xlsx'
 document.body.appendChild(link);link.click();link.remove()
 setTimeout(()=>URL.revokeObjectURL(url),30000)
}
async function orderList(){
 const q=reservationFilters()
 q.set('page',String(page.value));q.set('size','10')
 let data=await api((admin.value?'/admin':'/me')+'/reservations?'+q);rows.value=data.items;total.value=data.total
}
const audit=ref({venueId:'',actorId:'',action:'',from:'',to:''})
const auditPage=ref<any>({items:[],total:0,page:1})
const auditQuery=ref('')
async function loadAudit(next=1,query=new URLSearchParams(Object.entries(audit.value).filter(([,v])=>v)).toString()){
 const data=await api('/admin/audit-logs?page='+next+'&size=10&'+query)
 auditPage.value=data
 auditQuery.value=query
}
async function go(t:string){
 tab.value=t;rows.value=[];page.value=1;filter.value='';dateFilter.value='';endFilter.value='';vf.value='';keyword.value='';chosen.value=null;purpose.value='';key=''
 policy.value=await api('/booking-policy')
 if(!dates.value.includes(date.value))date.value=dates.value[0]
 await loadVenues()
 if(t==='预约规则'){draft.value={...policy.value};return}
 if(t==='公告管理'||t==='节假日'){await refreshSettings();return}
 if(isOrder.value)await orderList()
 else if(t==='站内消息')rows.value=await api('/me/messages')
 else if(t==='学生管理')rows.value=await api('/admin/students')
 else if(t==='操作日志'){audit.value={venueId:'',actorId:'',action:'',from:'',to:''};await loadAudit()}
 else if(t==='数据统计')rows.value=await api('/admin/statistics')
 else if(t!=='预约助手')await calendar()
}
async function pick(x:any){
 if(!admin.value){if(x.state==='空闲')chosen.value=x;return}
 let locked=x.state==='空闲'
 let reason=locked?prompt('请填写检修原因'):confirm('解除该时段检修？')?'解除':''
 if(reason?.trim()){await api('/admin/maintenance/slot','POST',{slotId:x.id,reason,locked});await calendar()}
}
async function submit(){
 if(!chosen.value||!purpose.value.trim())return flash('请选择位置并填写用途')
 if(!confirm(current.value.name+' '+chosen.value.code+'\n'+date.value+' '+time(hour.value)+'\n确认提交申请？'))return
 const data={slotId:chosen.value.id,purpose:purpose.value.trim()}
 if(!key||signature!==JSON.stringify(data)){key=crypto.randomUUID();signature=JSON.stringify(data)}
 try{await api('/reservations','POST',data,{'Idempotency-Key':key})}catch(e){await calendar();throw e}
 await go('我的预约');flash('已提交，请等待管理员审核')
}
async function change(o:any,action:string){
 const review=action!=='CANCEL'
 let reason=admin.value&&action!=='APPROVE'?prompt('请输入原因'):''
 if(reason===null||!confirm('确认'+({APPROVE:'已核对用途并通过',REJECT:'驳回',CANCEL:'取消'} as any)[action]+'？'))return
 try{await api((admin.value?'/admin':'')+'/reservations/'+o.id+(review?'/review':'/cancel'),'POST',{version:o.version,decision:action,reason,contentVerified:action==='APPROVE',confirmed:true})}finally{await orderList()}
}
async function edit(x?:any){
 const name=prompt('场馆名称',x?.name||'');if(!name)return
 const category=x?.category||prompt('类型：STUDY / LIBRARY / EXAM / BADMINTON','STUDY')
 const location=prompt('位置',x?.location||'');if(!location)return
 const capacity=Number(prompt('容纳人数',String(x?.capacity||10)))
 const units=x?0:Number(prompt('座位或球场数量','4'))
 const description=prompt('场馆简介',x?.description||'')||''
 await api('/admin/venues'+(x?'/'+x.id:''),x?'PUT':'POST',{name,category,location,capacity,units,description})
 await loadVenues()
}
async function toggle(x:any){
 if(!confirm('确认变更启用状态？已有订单保留。'))return
 const p=tab.value==='学生管理'?'/admin/students/'+encodeURIComponent(x.studentNo):'/admin/venues/'+x.id
 await api(p+'/enabled','PUT',{enabled:!x.enabled,confirmed:true});await go(tab.value)
}
async function openHours(id:string){
 const value=prompt('每日开放整点区间，例如 8-21');if(!value)return
 const [start,end]=value.split('-').map(Number)
 await api('/admin/venues/'+id+'/hours','PUT',{start,end});flash('开放时间已更新')
}
async function student(){
 let studentNo=prompt('学号');if(!studentNo)return
 await api('/admin/students','POST',{studentNo,fullName:prompt('姓名'),college:prompt('学院'),className:prompt('班级')});await go(tab.value)
}
async function issue(no:string){
 const result=await api('/admin/students/'+encodeURIComponent(no)+'/activation-code','POST')
 prompt('请将一次性激活码线下交给本人（24小时有效）',result.code)
}
async function submitted(id:string){
 await go('我的预约')
 flash('预约单 '+id+' 已提交，待审核')
}
function innerWidthCheck(){return false}
onMounted(()=>run(async()=>{try{me.value=await api('/me')}catch{return}await go(menu.value[0])}))
</script>
<template>
<div v-if="tip" class="toast">{{tip}}</div>
<div v-if="!me" class="login">
 <article><img src="./library.jpg" alt="自然光下的图书馆阅览大厅"></article>
 <form @submit.prevent="run(enter)"><h2>{{register?'激活学生账号':'登录'}}</h2><p>校园统一场馆预约平台</p>
 <template v-if="register"><input v-model="login.studentNo" placeholder="学号" required><input v-model="login.code" placeholder="管理员发放的激活码" required></template>
 <input v-model="login.username" placeholder="账号" required><input type="password" v-model="login.password" placeholder="密码" required>
 <button class="primary" :disabled="busy">{{register?'注册并激活':'登录'}}</button>
 <button type="button" @click="register=!register">{{register?'已有账号，去登录':'首次使用，激活学生账号'}}</button></form>
</div>
<template v-else>
<header><button aria-label="折叠菜单" @click="fold=!fold">☰</button><strong>校园场馆服务</strong><span>{{me.fullName||me.username}} · {{admin?'管理员':'学生'}}</span><button @click="run(leave)">退出</button></header>
<div class="shell" :class="{fold}">
<nav><small>{{admin?'管理工作台':'学生服务'}}</small>
<button v-for="t in menu" :class="{on:tab===t}" @click="fold=innerWidthCheck(); run(()=>go(t))">{{t}}</button></nav>
<main><h2>{{tab}}</h2>
<template v-if="tab==='场馆预约'||tab==='时段管理'">
<section class="tools">
<form class="tools" v-if="!admin" @submit.prevent="run(async()=>{await loadVenues();await calendar()})"><input v-model="keyword" placeholder="搜索场馆名称"><button>查询</button></form>
<select aria-label="场馆" v-model="venue" @change="run(calendar)"><option v-for="v in venues" :value="v.id">{{v.name}}</option></select>
<small v-if="current">{{current.category}} · 容量 {{current.capacity}} 人</small></section>
<div class="workspace"><section><h3>预约日期</h3>
<section v-if="!admin"><p>含今天可约 {{policy.windowDays}} 天 · 每日 {{policy.dailyHours}} 小时 · 最多 {{policy.pendingLimit}} 笔待审核 · 取消需提前 {{policy.cancelMinutes}} 分钟</p>
<article v-for="n in notices" :key="n.id"><strong>{{n.title}}</strong><p style="white-space:pre-wrap">{{n.body}}</p></article></section>
<div class="days"><button v-for="(x,i) in dates" :class="{on:x===date}" @click="date=x;run(calendar)">{{['今天','明天','后天'][i]||'周'+'日一二三四五六'[new Date(x+'T12:00:00').getDay()]}}<b>{{x.slice(5)}}</b></button></div>
<template v-if="slots.length"><h3>开始时间 <small>每次 1 小时</small></h3>
<div class="times"><button v-for="n in hours" :class="{on:n===hour}" @click="hour=n;chosen=null">{{pad(n)}}:00<small>余 {{free(n)}}</small></button></div>
<h3>{{current?.name}} · {{time(hour)}}</h3>
<div class="seats"><button v-for="x in slots.filter(x=>x.hourNo===hour)" :key="x.id" :class="{on:chosen?.id===x.id,locked:x.state==='检修'}" :disabled="busy||!(x.state==='空闲'||(admin&&x.state==='检修'))" @click="run(()=>pick(x))">{{x.code}}<small>{{x.state==='空闲'?[(x.nearWindow?'靠窗':''),(x.hasSocket?'插座':'')].filter(Boolean).join(' · ')||'空闲':x.state}}</small></button></div></template><p v-else>{{busy?'正在加载…':'暂无可展示的时段，请更换日期或场馆。'}}</p>
</section>
<section v-if="admin"><h3>检修管理</h3><p>点击空闲位置填写原因并锁定。点击检修中的位置可解锁。已有预约需先处理。</p></section>
<section v-else><h3>本次预约</h3><div class="ticket">{{date}}<h2>{{time(hour||0)}}</h2>{{current?.name}}　{{chosen?.code||'请选择位置'}}</div>
<textarea v-model="purpose" maxlength="200" rows="4" placeholder="填写预约用途，勿含个人信息"></textarea>
<button class="primary" :disabled="!chosen||busy" @click="run(submit)">提交预约</button><p>提交后等待审核。审核通过后须至少提前 {{policy.cancelMinutes}} 分钟取消。</p></section></div>
</template>
<template v-else-if="isOrder">
<section class="tools"><select v-model="filter"><option value="">全部状态</option><option v-for="(t,k) in status" :value="k">{{t}}</option></select>
<select v-model="vf"><option value="">全部场馆</option><option v-for="v in venues" :value="v.id">{{v.name}}</option></select>
<label>从 <input v-model="dateFilter" type="date" :max="endFilter"></label>
<label>至 <input v-model="endFilter" type="date" :min="dateFilter"></label>
<button v-if="admin" :disabled="busy" class="primary" @click="run(exportOrders)">导出全部匹配记录 (.xlsx)</button><button @click="page=1;run(orderList)">筛选</button><button @click="run(()=>go(tab))">重置</button></section>
<section v-for="o in rows" :key="o.id"><div class="tools"><b>{{o.venueName}} · {{o.resourceCode}}</b>{{label(o.startsAt)}}<em>{{status[o.status]}}</em></div>
<p>#{{o.id}}　{{admin?o.fullName+' · '+o.studentNo+'　':''}}{{o.purpose}}</p>
<p v-if="admin&&o.status==='PENDING'"><strong :style="{color:o.moderation==='MANUAL'?'#98450d':'#11634e'}">{{o.moderation==='MANUAL'?'用途需人工复核':'用途初筛通过，仍需审批'}}</strong></p><p v-if="o.rejectReason||o.cancelReason">{{o.rejectReason||o.cancelReason}}</p>
<div class="tools"><template v-if="admin&&o.status==='PENDING'"><button @click="run(()=>change(o,'APPROVE'))">核对用途并通过</button><button @click="run(()=>change(o,'REJECT'))">驳回</button></template>
<button v-if="admin?(['PENDING','APPROVED'].includes(o.status)&&Date.parse(o.startsAt)>Date.now()):Number(o.canCancel)" @click="run(()=>change(o,'CANCEL'))">{{admin?'紧急取消':'取消预约'}}</button></div></section>
<div class="tools"><button :disabled="page<=1||busy" @click="page--;run(orderList)">上一页</button>第 {{page}} 页 · 共 {{total}} 条<button :disabled="page*10>=total||busy" @click="page++;run(orderList)">下一页</button></div>
</template>
<template v-else-if="tab==='站内消息'"><p v-if="!rows.length">暂无消息</p><section v-for="m in rows"><b>{{m.venueName}} · {{m.resourceCode}}　{{label(m.startsAt)}}</b><p>{{m.body}}</p><button v-if="!m.readAt" @click="run(async()=>{await api('/me/messages/'+m.id+'/read','PUT');await go(tab)})">标为已读</button><small v-else>已读</small></section></template>
<template v-else-if="tab==='场馆管理'"><button @click="run(()=>edit())">＋ 新增场馆</button><section v-for="x in venues"><h3>{{x.name}} · {{x.enabled?'开放':'停用'}}</h3><p>{{x.location}} · 容量 {{x.capacity}} 人　{{x.description}}</p><div class="tools"><button @click="run(()=>edit(x))">编辑</button><button @click="run(()=>openHours(x.id))">开放时间</button><button @click="run(()=>toggle(x))">{{x.enabled?'停用':'恢复'}}</button></div></section></template>
<template v-else-if="tab==='学生管理'"><button @click="run(student)">＋ 录入学生</button><section class="tools" v-for="x in rows"><b>{{x.fullName}} · {{x.studentNo}}</b>{{x.college}} {{x.className}}　{{x.username}}<button v-if="x.username" @click="run(()=>toggle(x))">{{x.enabled?'禁用':'恢复'}}</button><button v-else @click="run(()=>issue(x.studentNo))">签发激活码</button></section></template>
<section v-else-if="tab==='预约规则'" class="settings">
<h3>全校预约规则 · 版本 {{policy.version}}</h3>
<p>新规则立即生效。已提交的预约保留原取消截止时间。</p>
<form @submit.prevent="run(savePolicy)">
<label>可预约天数（含今天）<input type="number" required min="1" max="30" v-model.number="draft.windowDays"></label>
<label>每日上限（小时）<input type="number" required min="1" max="24" v-model.number="draft.dailyHours"></label>
<label>待审核上限（笔）<input type="number" required min="1" max="30" v-model.number="draft.pendingLimit"></label>
<label>取消需提前（分钟）<input type="number" required min="1" max="1440" v-model.number="draft.cancelMinutes"></label>
<button>发布新版本</button></form></section>
<section v-else-if="tab==='公告管理'||tab==='节假日'" class="settings">
<h3>{{tab}}</h3>
<select aria-label="管理场馆" :disabled="busy" v-model="venue" @change="run(refreshSettings)"><option v-for="v in venues" :value="v.id">{{v.name}}</option></select>
<p v-if="!venue">暂无授权场馆</p>
<template v-else-if="tab==='公告管理'">
<form @submit.prevent="run(saveNotice)">
<input required maxlength="120" placeholder="公告标题" v-model.trim="notice.title">
<textarea required maxlength="5000" rows="4" placeholder="公告内容" v-model.trim="notice.body"></textarea>
<label>开始（北京时间）<input type="datetime-local" required v-model="notice.startsAt"></label>
<label>结束（北京时间）<input type="datetime-local" required v-model="notice.endsAt"></label>
<button>{{notice.id?'保存修改':'发布公告'}}</button>
<button type="button" v-if="notice.id" @click="notice=blank()">取消编辑</button></form>
<article v-for="n in notices" :key="n.id"><h4>{{n.title}}</h4>{{label(n.startsAt)}} 至 {{label(n.endsAt)}}<p>{{n.body}}</p>
<span v-if="n.withdrawn">已撤回</span><template v-else>
<button @click="notice={...n,startsAt:n.startsAt.slice(0,16),endsAt:n.endsAt.slice(0,16)}">编辑</button>
<button @click="run(()=>withdraw(n.id))">撤回</button></template></article>
</template>
<template v-else>
<p>指定日期优先于每周开放时间。已有预约冲突时不能闭馆或缩短开放时间。</p>
<form @submit.prevent="run(()=>saveDay())">
<input type="date" required :min="day(0)" v-model="holiday.date">
<label><input type="checkbox" v-model="holiday.closed">全天闭馆</label>
<template v-if="!holiday.closed">
<label>开放小时<input type="number" min="0" max="23" required v-model.number="holiday.openHour"></label>
<label>结束小时<input type="number" min="1" max="24" required v-model.number="holiday.closeHour"></label></template>
<button>保存当日安排</button></form>
<p v-if="!special.length">暂无特殊日期，按每周规则开放。</p>
<article v-for="x in special" :key="x.specialDate">{{x.specialDate}} · {{x.closed?'全天闭馆':x.openHour+':00 至 '+x.closeHour+':00'}}
<button v-if="x.specialDate>=day(0)" @click="run(()=>saveDay(x.specialDate))">恢复每周规则</button></article>
</template></section>
<section v-else-if="tab==='操作日志'">
<h3>预约操作日志 · 共 {{auditPage.total}} 条</h3>
<form @submit.prevent="run(()=>loadAudit())">
<select aria-label="日志场馆" v-model="audit.venueId"><option value="">全部授权场馆</option><option v-for="v in venues" :key="v.id" :value="v.id">{{v.name}}</option></select>
<input v-model.trim="audit.actorId" placeholder="操作人编号" pattern="[1-9][0-9]{0,18}">
<select v-model="audit.action" aria-label="操作类型"><option value="">全部操作</option><option value="APPROVED">通过</option><option value="REJECTED">驳回</option><option value="CANCEL">学生取消</option><option value="ADMIN_CANCEL">管理员取消</option><option value="EXPORT">导出记录</option></select>
<label>从 <input type="date" v-model="audit.from"></label>
<label>至 <input type="date" v-model="audit.to"></label>
<button type="submit">查询</button>
</form>
<p v-if="!auditPage.items.length">没有符合条件的操作记录</p>
<article v-for="x in auditPage.items" :key="x.id">
<h4>{{x.createdAt.slice(0,19).replace('T',' ')}} · {{venues.find(v=>v.id===x.venueId)?.name || x.venueId}}</h4>
操作人 {{x.actorId || '系统'}} · {{({APPROVED:'通过',REJECTED:'驳回',CANCEL:'学生取消',ADMIN_CANCEL:'管理员取消',EXPORT:'导出记录'} as Record<string,string>)[x.action] || x.action}} · {{x.action==='EXPORT'?'场馆 #'+x.venueId:'预约 #'+x.objectId}} · {{x.outcome}}
<details><summary>追踪编号</summary>{{x.traceId}}</details>
</article>
<button :disabled="auditPage.page===1" @click="run(()=>loadAudit(auditPage.page-1,auditQuery))">上一页</button>
第 {{auditPage.page}} 页
<button :disabled="auditPage.page*10>=auditPage.total" @click="run(()=>loadAudit(auditPage.page+1,auditQuery))">下一页</button>
</section>
<section v-else-if="tab==='数据统计'"><h3>累计提交 {{rows.reduce((sum,x)=>sum+Number(x.amount),0)}} 笔</h3><p>仅统计授权场馆，含取消、驳回。</p><div class="bars"><div v-for="x in rows"><b>{{x.amount}}</b><i :style="{height:Math.max(2,180*x.amount/Math.max(1,...rows.map(y=>y.amount)))+'px'}"></i>{{x.name}}</div></div></section>
<Assistant v-else-if="tab==='预约助手'" :api="api" @submitted="submitted"/>
</main></div></template></template>
<style>
*{box-sizing:border-box}body{margin:0;color:#1b3553;background:#f4f6fa;font:14px/1.65 "Microsoft YaHei",sans-serif}button,input,textarea,select{font:inherit;padding:9px 14px;border:1px solid #d9e1ea;border-radius:6px;background:white;color:inherit;max-width:100%}button{cursor:pointer;font-weight:550}button:hover:not(:disabled){background:#e0edff;color:#145a94}button:disabled{cursor:default;background:#eef1f6;color:#8995a4}small,p,nav small{color:#61768f}h1,h2,h3{margin:0 0 15px}header,.tools{display:flex;align-items:center;gap:12px;flex-wrap:wrap}header{background:#163355;color:white;height:64px;padding:0 2%;flex-wrap:nowrap}header button{background:none;color:white;border:none}header strong{font-size:17px}header span{margin-left:auto}
.shell{display:grid;grid-template-columns:190px minmax(0,1fr);min-height:calc(100vh - 64px)}nav{padding:28px 12px;background:white;border-right:1px solid #dae3ef}nav button{display:block;width:100%;text-align:left;border:0;margin:6px 0;color:#48617e;padding:13px}nav small{padding-left:12px}.fold nav{display:none}.fold{grid-template-columns:1fr}main{margin:0 auto;padding:30px;width:100%;max-width:1250px}section{border:1px solid #dfe6ee;background:white;padding:22px;border-radius:10px;margin:12px 0}.workspace{display:grid;grid-template-columns:minmax(0,1fr) 285px;gap:16px;align-items:start}.days,.times,.seats{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:6px;margin-bottom:20px}.days button,.times button,.seats button{padding:9px 1px}.days b,button small{display:block;color:inherit}.on,.primary{background:#215eac;color:white;border-color:#215eac}.seats{grid-template-columns:repeat(4,1fr);padding:16px;background:#f4f7fb;gap:14px}.seats button{border-bottom:4px solid #a0badd}.seats .locked{background:#fff2d9;color:#935811}.ticket{padding:15px;background:#eef4fc;border-left:3px solid #245aa2}textarea,.primary{width:100%}textarea{margin:15px 0}em{margin-left:auto;background:#eef4ff;color:#215eac;font-style:normal;padding:4px 10px;border-radius:6px}.result{border-top:1px solid #edf0f6;margin-top:15px;padding-top:16px}.toast{position:fixed;z-index:9;bottom:5%;left:50%;transform:translateX(-50%);background:#132e4c;color:white;padding:12px 22px;border-radius:8px}.bars{display:flex;gap:24px;overflow:auto;align-items:end}.bars div{text-align:center;min-width:90px}.bars i{display:block;background:#3270b9;width:45px;margin:6px auto}
.login{display:grid;grid-template-columns:1.2fr 1fr;max-width:890px;margin:10vh auto;background:white;border-radius:14px;overflow:hidden;box-shadow:0 15px 60px #153b6012}.login article{position:relative;min-height:420px;background:#ede8df}.login article img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;object-position:50% 50%}.login form{padding:48px 36px;align-self:center}.login input,.login button{width:100%;margin-top:12px}
@media(max-width:1060px){.workspace{grid-template-columns:1fr}.shell:not(.fold){grid-template-columns:145px minmax(0,1fr)}main{padding:18px}}
@media(max-width:760px){.shell:not(.fold){display:block}nav{padding:6px;display:flex;overflow:auto}nav small{display:none}nav button{white-space:nowrap;text-align:center;margin:0;padding:10px}.login{display:block;margin:5%}.login article{min-height:0;height:clamp(130px,38vw,210px)}.login form{padding:24px}main{padding:12px}section{padding:12px}.days,.times{font-size:11px;gap:3px}.seats{padding:8px;gap:8px}.tools,header{gap:6px}header strong{font-size:14px}header span{font-size:12px}header button{padding:6px}.tools input{max-width:70%}.workspace{gap:0}.workspace section{min-width:0}}
.settings form{display:grid;gap:14px;max-width:580px;margin:20px 0}.settings label{display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap}.settings article{border-top:1px solid #dde5ed;padding:16px 0;overflow-wrap:anywhere}.settings textarea{font:inherit;padding:12px;border:1px solid #ccd9e4;border-radius:10px}.days{overflow-x:auto}.days button{min-width:64px}</style>
