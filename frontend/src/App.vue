<script setup>
import { useRouter } from 'vue-router'
import { call, clearSession, notice, run, session } from './api'
const router = useRouter()
function logout() { return run(async () => { await call('delete','/sessions/current'); clearSession(); await router.push('/') }, '已退出登录') }
</script>
<template>
  <header class="top"><div class="nav wrap">
    <RouterLink class="brand" to="/"><i>↻</i><span>课间集<small>CAMPUS REUSE CLUB</small></span></RouterLink>
    <nav aria-label="主导航"><RouterLink to="/">逛集市</RouterLink>
      <RouterLink v-if="session.profile?.role==='BUYER'" to="/cart">购物车</RouterLink>
      <RouterLink v-if="['BUYER','MERCHANT'].includes(session.profile?.role)" to="/orders">订单</RouterLink>
      <RouterLink v-if="session.profile?.role==='MERCHANT'" to="/merchant">我的店铺</RouterLink>
      <RouterLink v-if="session.profile?.role==='ADMIN'" to="/admin">管理后台</RouterLink>
      <RouterLink v-if="session.profile" to="/me">{{session.profile.role==='ADMIN'?'管理工作台':'个人中心'}}</RouterLink>
      <button v-if="session.profile" class="quiet" @click="logout">退出</button><RouterLink v-else class="button" to="/login">登录 / 注册</RouterLink>
    </nav>
  </div></header>
  <div v-if="notice" class="toast" role="status">{{notice}} <button class="quiet" aria-label="关闭提示" @click="notice=''">×</button></div>
  <main class="wrap"><RouterView :key="$route.path" /></main>
  <footer class="wrap footer"><b>课间集 / CAMPUS REUSE CLUB</b><span>校园二手交易实验 · 钱包为模拟资金</span></footer>
</template>
