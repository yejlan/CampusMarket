<script setup>
import { computed, onMounted, ref } from 'vue'
import { call, run, session } from '../api'

const dashboard = ref(null)
const loading = ref(true)
const destination = tab => ({ path: '/admin', query: { tab } })
const cards = computed(() => [
  { title: '待审注册', count: dashboard.value?.registration,
    note: dashboard.value ? '买家 '+dashboard.value.buyers+' 人 · 商家 '+dashboard.value.merchants+' 家' : '买家与商家注册申请',
    action: '处理注册审核', to: destination('registrations') },
  { title: '待审商品', count: dashboard.value?.products, note: '核对商品信息与图片后发布',
    action: '处理商品审核', to: destination('products') },
  { title: '启用中的轮播', count: dashboard.value?.banners, note: '管理首页推荐和活动内容',
    action: '维护首页轮播', to: destination('banners') }
])

onMounted(async () => {
  await run(async () => {
    const [registrations, products, banners] = await Promise.all([
      call('get', '/admin/members?status=PENDING'),
      call('get', '/admin/products'),
      call('get', '/admin/banners')
    ])
    dashboard.value = {
      registration: registrations.length,
      buyers: registrations.filter(row => row.profile.role === 'BUYER').length,
      merchants: registrations.filter(row => row.profile.role === 'MERCHANT').length,
      products: products.length,
      banners: banners.filter(row => row.enabled).length
    }
  })
  loading.value = false
})
</script>

<template>
  <section class="shopbanner workspace-heading">
    <span class="eyebrow">CAMPUS CONTROL ROOM / 管理员专区</span>
    <h1>管理工作台</h1>
    <p>{{session.profile.name}}，在这里查看待办并进入常用管理功能。</p>
    <RouterLink class="button light" to="/admin">进入管理后台 ↗</RouterLink>
  </section>

  <div class="sectionhead"><h2>平台待办与内容</h2></div>
  <section class="metrics workspace-cards" aria-label="平台待办与内容" :aria-busy="loading">
    <article v-for="card in cards" :key="card.title" class="metric">
      <h3>{{card.title}}</h3>
      <strong>{{card.count ?? '—'}}</strong>
      <p>{{card.note}}</p>
      <RouterLink :to="card.to">{{card.action}} →</RouterLink>
    </article>
  </section>
  <p v-if="!loading && !dashboard" class="muted">暂时无法获取待办数量，仍可通过入口进入管理后台。</p>

  <section class="panel workspace-tools">
    <div>
      <h2>账号与权限</h2>
      <p><span class="badge">平台管理员</span> · 登录账号 {{session.profile.loginId}} · ID {{session.profile.id}}</p>
      <p class="muted">可审核注册和商品、管理首页内容及处理平台风控。</p>
    </div>
    <div class="actions" aria-label="常用管理功能">
      <RouterLink class="button outline" :to="destination('members')">用户管理</RouterLink>
      <RouterLink class="button outline" :to="destination('blocks')">平台黑名单</RouterLink>
      <RouterLink class="button outline" :to="destination('fees')">商家手续费</RouterLink>
    </div>
  </section>
</template>

<style scoped>
.workspace-heading { padding: clamp(24px, 5vw, 52px); }
.workspace-cards .metric { display: flex; flex-direction: column; align-items: flex-start; margin-bottom: 0; }
.workspace-cards a { margin-top: auto; font-weight: 700; }
.workspace-tools { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px 24px; }
.workspace-tools p:last-child { margin-bottom: 0; }
</style>
