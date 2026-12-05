<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { call, pics, refresh, run, session, yuan } from '../api'
const router=useRouter(),items=ref([]),selectedIds=ref([]),points=ref(0),busy=ref(false)
const productIds=computed(()=>items.value.map(row=>row.product.id))
const allSelected=computed(()=>productIds.value.length>0&&selectedIds.value.length===productIds.value.length)
const selectedItems=computed(()=>items.value.filter(row=>selectedIds.value.includes(row.product.id)))
const gross=computed(()=>selectedItems.value.reduce((sum,row)=>sum+row.product.price*row.quantity,0))
const eligiblePoints=computed(()=>selectedItems.value.reduce((sum,row)=>sum+Math.floor(row.product.price*row.quantity/100)*100,0))
const maxPoints=computed(()=>Math.floor(Math.min(session.profile?.points||0,eligiblePoints.value)/100)*100)
watch(maxPoints,limit=>{if(points.value>limit)points.value=limit})
function toggleAll(event){selectedIds.value=event.target.checked?[...productIds.value]:[]}
async function load(initial=false){
  items.value=await call('get','/cart/items')
  selectedIds.value=initial?[...productIds.value]:selectedIds.value.filter(id=>productIds.value.includes(id))
  await refresh()
}
onMounted(()=>run(()=>load(true)))
async function changeCart(action,success){
  if(busy.value)return
  busy.value=true
  try{await run(action,success)}finally{busy.value=false}
}
function update(row,event){
  const input=event.target,quantity=input.valueAsNumber,valid=input.reportValidity()
  input.value=row.quantity
  if(!valid||quantity===row.quantity)return
  return changeCart(async()=>{await call('put','/cart/items/'+row.product.id,{quantity});await load()},'购物车已更新')
}
function remove(row){return changeCart(async()=>{await call('delete','/cart/items/'+row.product.id);await load()})}
function checkout(){
  if(!selectedIds.value.length)return
  return changeCart(async()=>{
    await call('post','/orders',{points:points.value||0,productIds:selectedIds.value})
    await refresh()
    await router.push('/orders')
  },'所选商品已下单，货款已进入托管')
}
</script>
<template>
  <div class="pagehead"><span class="eyebrow">YOUR BAG</span><h1>购物车</h1><p>勾选想买的商品，跨店也能一次结算。</p></div>
  <p v-if="!items.length" class="empty">购物车还空着，去集市挑件好物吧。</p>
  <div v-else class="checkout">
    <div class="stack">
      <div class="row spread">
        <label class="check"><input type="checkbox" :checked="allSelected" :indeterminate="selectedIds.length>0&&!allSelected" :disabled="busy" @change="toggleAll">全选</label>
        <span class="muted">已选 {{selectedIds.length}} / {{items.length}} 种商品</span>
      </div>
      <article v-for="row in items" :key="row.product.id" class="panel cartrow">
        <input v-model="selectedIds" :value="row.product.id" :aria-label="'选择 '+row.product.name" :disabled="busy" type="checkbox">
        <img :src="pics(row.product.images)[0]" :alt="row.product.name">
        <div><RouterLink :to="'/products/'+row.product.id"><h3>{{row.product.name}}</h3></RouterLink><RouterLink :to="'/shops/'+row.product.merchantId">店铺 #{{row.product.merchantId}}</RouterLink><p>{{yuan(row.product.price)}} · 库存 {{row.product.stock}}</p></div>
        <input :value="row.quantity" :disabled="busy" class="quantity" aria-label="数量" type="number" min="1" max="1000" required @change="update(row,$event)">
        <button class="quiet danger" :disabled="busy" @click="remove(row)">移除</button>
      </article>
    </div>
    <form class="panel stack" @submit.prevent="checkout">
      <h2>本次结算</h2>
      <div class="row spread"><span>已选商品总额</span><b>{{yuan(gross)}}</b></div>
      <label>使用积分（100 积分抵 1 元）<input v-model.number="points" type="number" min="0" :max="maxPoints" step="100" :disabled="busy||!selectedIds.length"></label>
      <small>当前 {{session.profile?.points}} 积分，最多使用 {{maxPoints}} 积分</small>
      <div class="row spread"><span>模拟钱包支付</span><strong class="price">{{yuan(gross-(points||0))}}</strong></div>
      <p>余额 {{yuan(session.profile?.balance)}}</p>
      <button :disabled="busy||!selectedIds.length">结算所选商品</button>
      <small>未勾选的商品会留在购物车。所选商品库存不足或钱包余额不足时，整批订单不会创建。</small>
    </form>
  </div>
</template>
