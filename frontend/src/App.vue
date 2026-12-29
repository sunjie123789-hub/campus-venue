<script setup lang="ts">
import {ref,onMounted} from 'vue'
const state=ref('正在连接')
async function probe(){
  try {
    const response=await fetch('/api/health')
    state.value=response.ok && (await response.json()).status==='UP'?'后端已连接':'响应异常'
  } catch {state.value='未连接，请先启动 Spring Boot'}
}
onMounted(probe)
</script>
<template>
  <header>校园场馆服务　/　开发环境</header>
  <main>
    <h1>接口联调</h1>
    <p>GET /api/health　<strong>{{state}}</strong></p>
    <button @click="probe">重新检查</button>
    <h2>练习 01 · 场馆详情</h2>
    <p>完成后端 catalog 包中的七处 TODO 后，测试编号为 1 的场馆。</p>
    <a href="/api/venues/1">请求 GET /api/venues/1</a>
  </main>
</template>
<style>
body{margin:0;color:#203657;background:#f4f6f9;font:16px/1.7 system-ui}header{background:#183153;color:white;padding:16px 6%}main{max-width:750px;margin:4vh auto;background:white;padding:4%;border:1px solid #e1e6ee}button{background:#245bb1;color:white;padding:8px 20px;border:0;border-radius:5px;cursor:pointer}h2{margin-top:32px;font-size:20px}a{color:#245bb1}
</style>
