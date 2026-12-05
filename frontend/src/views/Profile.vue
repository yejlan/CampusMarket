<script setup>
import { onMounted, ref } from 'vue'
import { call, labels, localTime, refresh, run, session, yuan } from '../api'
import AdminWorkspace from '../components/AdminWorkspace.vue'
const entries=ref([])
onMounted(()=>{
  if (!['BUYER','MERCHANT'].includes(session.profile?.role)) return
  return run(async()=>{await refresh();entries.value=await call('get','/me/ledger')})
})
</script>
<template>
  <AdminWorkspace v-if="session.profile?.role==='ADMIN'" />
  <template v-else-if="session.profile">
    <div class="pagehead"><span class="eyebrow">MY CAMPUS</span><h1>你好，{{session.profile?.name}}</h1><p>{{labels[session.profile?.role]}} · 账号 {{session.profile?.loginId}} · ID {{session.profile?.id}}</p></div><section class="metrics"><article class="metric"><small>模拟钱包</small><strong>{{yuan(session.profile?.balance)}}</strong><p>管理员后台充值</p></article><article class="metric"><small>可用积分</small><strong>{{session.profile?.points}}</strong><p>消费 1 元得 1 积分，100 分抵 1 元</p></article><article class="metric"><small>账号资料</small><h3>{{session.profile?.phone}}</h3><p>{{session.profile?.email || '未填写邮箱'}}<br>{{session.profile?.city || '校园'}} · {{session.profile?.gender}} · 银行卡尾号 {{session.profile?.bankTail || '—'}}</p></article></section><section v-if="session.profile?.role==='MERCHANT'" class="panel"><h2>店铺状态</h2><p>等级 {{session.profile.merchantLevel}} · {{session.profile.shopClosed?'临时关闭':'正常营业'}}</p><p>发布限制截止：{{localTime(session.profile.bannedUntil)}}</p></section><section class="panel"><h2>钱包与积分流水</h2><div class="table-scroll"><table><thead><tr><th>时间</th><th>类型</th><th>订单</th><th>钱包变动</th><th>积分变动</th></tr></thead><tbody><tr v-for="entry in entries" :key="entry.id"><td>{{localTime(entry.createdAt)}}</td><td>{{labels[entry.kind]||entry.kind}}</td><td>{{entry.orderId||'—'}}</td><td>{{yuan(entry.cashDelta)}}</td><td>{{entry.pointsDelta}}</td></tr></tbody></table></div><p v-if="!entries.length" class="empty">暂无流水。此处仅记录模拟资金，不接入真实支付。</p></section>
  </template>
</template>
