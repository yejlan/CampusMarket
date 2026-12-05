<script setup>
import { onMounted, ref } from 'vue'
import { call, run } from '../api'
const rows=ref([]),buyerId=ref(null),reason=ref('')
async function load(){rows.value=await call('get','/blocks')}
onMounted(()=>run(load))
function add(){run(async()=>{await call('put','/blocks/'+buyerId.value,{text:reason.value});await load();buyerId.value=null;reason.value=''},'已限制该买家购买')}
function remove(row){run(async()=>{await call('delete','/blocks/'+row.buyerId);await load()},'限制已解除')}
</script>
<template><section class="panel"><h2>买家黑名单</h2><form class="fields" @submit.prevent="add"><label>买家用户 ID<input v-model.number="buyerId" required type="number" min="1"></label><label>限制原因<input v-model.trim="reason" required maxlength="500"></label><button>加入黑名单</button></form><p class="muted">管理员限制全平台购买，商家仅限制自己店铺购买；结算时再次校验。</p><div v-for="row in rows" :key="row.buyerId" class="row spread review"><span>#{{row.buyerId}} {{row.name}} · {{row.reason}}</span><button class="outline" @click="remove(row)">解除</button></div><p v-if="!rows.length" class="muted">暂无限制记录。</p></section></template>
