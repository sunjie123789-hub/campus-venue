<script setup lang="ts">
import {ref,onMounted} from 'vue'
const props=defineProps<{api:Function}>()
const emit=defineEmits<{submitted:[id:string]}>()
const chat=ref<any[]>([]),turn=ref<any>(),draft=ref<any>(),selection=ref<any>()
const query=ref(''),purpose=ref(''),model=ref(false),busy=ref(false),error=ref('')
const rules=ref(false),question=ref(''),reply=ref<any>()
async function askRule(q:string){
 if(!q.trim())return
 question.value=q;reply.value=null
 reply.value=await props.api('/assistant/rules','POST',{question:q,useModel:model.value})
}
const stamp=(x:string)=>x.slice(0,16).replace('T',' ')
async function run(task:()=>Promise<void>){
 if(busy.value)return
 busy.value=true;error.value=''
 try{await task()}catch(e:any){error.value=e.message}finally{busy.value=false}
}
async function reset(){
 await props.api('/assistant/context','DELETE')
 turn.value=draft.value=selection.value=null
 chat.value=[];query.value=purpose.value=''
}
onMounted(()=>run(reset))
async function ask(text:string){
 if(!text)return
 draft.value=selection.value=null;purpose.value=''
 const reply=await props.api('/assistant/turns','POST',{text,revision:turn.value?.revision??0,useModel:model.value&&text!=='刷新余位'})
 turn.value=reply;query.value=''
 chat.value=[...chat.value.slice(-3),{text,answer:reply.message}]
}
async function prepare(){
 draft.value=await props.api('/assistant/drafts','POST',{slotId:selection.value.slotId,revision:turn.value.revision,purpose:purpose.value})
}
async function submit(){
 try{
  const result=await props.api('/assistant/drafts/'+draft.value.id+'/confirm','POST')
  if(!result?.id)throw Error('请到我的预约核对提交结果')
  emit('submitted',result.id)
 }catch(e:any){
  if(e.status===409)await ask('刷新余位')
  throw e
 }
}
</script>
<template>
<section class="assistant">
<div class="tools modes">
<button :aria-pressed="!rules" @click="rules=false;error=''">查空位与推荐</button>
<button :aria-pressed="rules" @click="rules=true;error=''">预约规则问答</button>
</div>
<template v-if="rules">
<h3>预约规则问答</h3>
<p>答案来自本系统的预约规则与当前配置，不代表学校正式规章。</p>
<form class="tools" @submit.prevent="run(()=>askRule(question))">
<input required maxlength="300" v-model.trim="question" placeholder="例如，审核通过后还能取消吗？">
<button :disabled="busy">提问</button></form>
<div class="tools"><button v-for="q in ['每天能约几小时？','可以提前几天预约？','怎么取消？','草稿会占位吗？']" @click="run(()=>askRule(q))">{{q}}</button></div>
<label><input type="checkbox" v-model="model">使用 DeepSeek 整理答案（发送问题与检索到的规则，请勿输入个人信息）</label>
<article class="summary" v-if="reply">
<b>{{reply.generated?'模型整理':'本地检索'}} · 规则版本 {{reply.version}}</b>
<p style="white-space:pre-line">{{reply.answer}}</p>
<details v-if="reply.sources.length"><summary>查看依据（{{reply.sources.length}}）</summary>
<p v-for="source in reply.sources"><b>{{source.title}}</b>　{{source.content}}</p></details>
</article>
</template>
<template v-else>
<div class="tools"><h3>预约助手</h3><button @click="run(reset)">重新开始</button></div>
<p v-if="!chat.length">想去哪儿，什么时候用？可以先选个例子，再补充条件。</p>
<div v-for="(line,i) in chat" :key="i" class="exchange"><p>{{line.text}}</p>{{line.answer}}</div>
<div v-if="turn" class="summary">
当前条件 · {{turn.filters.date||'日期待定'}}
<span v-if="turn.filters.startHour!=null"> · {{turn.filters.startHour}}:00 至 {{turn.filters.endHour}}:00</span>
{{turn.filters.kind==='COURT'?' · 球场':turn.filters.kind==='SEAT'?' · 座位':''}}
{{turn.filters.nearWindow?' · 靠窗':''}}{{turn.filters.hasSocket?' · 插座':''}}
</div>
<form class="tools" @submit.prevent="run(()=>ask(query))">
<input maxlength="500" v-model.trim="query" required placeholder="例如，明天下午三点有靠窗的位置吗？">
<button :disabled="busy">发送</button></form>
<div class="tools"><button v-for="q in (chat.length?['还要带插座','改成后天上午','不用靠窗']:['明天下午靠窗自习','后天晚上七点打羽毛球'])" @click="run(()=>ask(q))">{{q}}</button></div>
<label><input type="checkbox" v-model="model">使用 DeepSeek 解析（仅发送本轮输入和当天日期，请勿填写个人信息）</label>
<p v-if="turn?.candidates.length">按近 30 天已通过预约的场馆、时段和设施偏好推荐，最多 3 项。暂无历史时优先展示较早的空位。</p>
<template v-if="!draft">
<div class="tools result" v-for="x in turn?.candidates" :key="x.slotId">
<b>{{x.venueName}} · {{x.resourceCode}}</b>{{stamp(x.startsAt)}}–{{x.endsAt.slice(11,16)}}<small>{{x.reason}}</small>
<button @click="selection=x">{{selection?.slotId===x.slotId?'已选择':'选择'}}</button></div>
<form v-if="selection" class="tools" @submit.prevent="run(prepare)">
<b>{{selection.venueName}} · {{selection.resourceCode}} · {{stamp(selection.startsAt)}}</b>
<input v-model.trim="purpose" required maxlength="200" placeholder="填写用途，勿含个人信息"><button>核对预约</button></form>
</template>
<article v-else class="summary">
<h3>请确认预约信息</h3>
<b>{{draft.selection.venueName}} · {{draft.selection.resourceCode}}</b>
<p>{{stamp(draft.selection.startsAt)}}–{{draft.selection.endsAt.slice(11,16)}}（北京时间）</p>
<p>用途 · {{draft.purpose}}</p>
<p>待审核时可取消。审核通过后最晚可于 {{stamp(draft.cancelDeadline)}} 取消。</p>
<p>草稿不占位，将于 {{draft.expiresAt.slice(11,19)}} 失效。</p>
<div class="tools"><button :disabled="busy||!!query" @click="run(submit)">确认提交预约</button><button :disabled="busy" @click="draft=null">返回修改</button></div>
</article>
</template>
<p v-if="busy">处理中…</p><p role="alert" v-if="error">{{error}}</p>
</section>
</template>
<style scoped>
.assistant{max-width:900px;margin:auto}.tools{margin:14px 0;flex-wrap:wrap}.tools input{flex:1;min-width:170px}label{display:block;color:#51677b;font-size:13px}label input{width:auto;vertical-align:middle}.exchange{line-height:1.7;overflow-wrap:anywhere}.exchange p{width:fit-content;max-width:86%;margin:18px 0 10px auto;background:#e8f2ff;border-radius:14px 14px 2px 14px;padding:9px 16px}.summary{background:#eff7f6;padding:16px;margin-top:20px;border-radius:10px;color:#164e49;overflow-wrap:anywhere}.result small{color:#49736c}[role=alert]{color:#ad3024}
.modes button[aria-pressed=false]{background:#edf2f8;color:#25446a}.modes{border-bottom:1px solid #dae3ed;padding-bottom:14px}</style>
