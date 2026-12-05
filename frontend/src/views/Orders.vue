<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { call, labels, localTime, refresh, run, session, yuan } from '../api'
const orderGroups=[
  {key:'all',label:'全部订单'},
  {key:'paid',label:'待发货',statuses:['PAID']},
  {key:'shipped',label:'待收货',statuses:['SHIPPED']},
  {key:'completed',label:'已完成',statuses:['COMPLETED']},
  {key:'returning',label:'退货处理中',statuses:['RETURN_REQUESTED','RETURN_APPROVED','RETURN_SHIPPED']},
  {key:'returned',label:'已退货',statuses:['RETURNED']},
  {key:'rejected',label:'退货已拒绝',statuses:['RETURN_REJECTED']}
]
const orders=ref([]),filter=ref('all'),loading=ref(true),active=ref(null),mode=ref(''),busy=ref(false),text=ref(''),review=reactive({stars:5,serviceStars:5,content:''}),rating=ref(null)
const buyer=session.profile?.role==='BUYER'
const matches=(order,group)=>!group.statuses||group.statuses.includes(order.status)
const selectedGroup=computed(()=>orderGroups.find(group=>group.key===filter.value))
const visibleOrders=computed(()=>orders.value.filter(order=>matches(order,selectedGroup.value)))
const orderCounts=computed(()=>Object.fromEntries(orderGroups.map(group=>[group.key,orders.value.filter(order=>matches(order,group)).length])))
async function load(){orders.value=await call('get','/orders');await refresh()}
onMounted(async()=>{await run(load);loading.value=false})
function open(order,action){active.value=order;mode.value=action;text.value='';review.content='';review.stars=5;review.serviceStars=5}
function action(order,path,data,method='put'){return run(async()=>{await call(method,'/orders/'+order.id+path,data);await load()},'操作成功')}
async function submit(){busy.value=true;try{await run(async()=>{
  const base='/orders/'+active.value.id
  if(mode.value==='ship')await call('put',base+'/shipment',{reference:text.value})
  if(mode.value==='request')await call('post',base+'/return',{text:text.value})
  if(mode.value==='returnship')await call('put',base+'/return/shipment',{reference:text.value})
  if(['review','purchaseReview','returnReview'].includes(mode.value))await call('post',base+'/reviews',{...review,serviceStars:buyer?review.serviceStars:null,type:mode.value==='returnReview'?'RETURN':'PURCHASE'})
  active.value=null;await load()
},'操作成功')}finally{busy.value=false}}
function canReturn(order){return order.status==='COMPLETED'&&!order.returnReason&&Date.now()-new Date(order.completedAt+'Z').getTime()<86400000}
function viewBuyer(order){run(async()=>{rating.value=await call('get','/buyers/'+order.buyerId+'/rating')})}
</script>
<template>
<div class="pagehead">
  <span class="eyebrow">TRADING STORIES</span>
  <h1>{{buyer?'我的订单':'店铺订单'}}</h1>
  <p class="muted">按订单状态查看进度与可用操作。</p>
</div>
<nav class="order-filters" aria-label="订单状态筛选">
  <button v-for="group in orderGroups" :key="group.key" type="button" :class="{outline:filter!==group.key}"
    :aria-pressed="filter===group.key" @click="filter=group.key">
    {{group.label}}<span class="order-count">{{loading?'—':orderCounts[group.key]}}</span>
  </button>
</nav>
<p class="note">发货起 7 天未确认收货将自动结算；收货后 24 小时内可申请退货。评价与服务星级公开展示。</p>
<div class="stack"><article v-for="order in visibleOrders" :key="order.id" class="panel"><div class="row spread"><small>#{{order.id}} · {{localTime(order.createdAt)}}</small><span class="badge">{{labels[order.status]}}</span></div><RouterLink :to="'/products/'+order.productId"><h3>{{order.productName}} × {{order.quantity}}</h3></RouterLink><p>总价 {{yuan(order.gross)}} · 实付 {{yuan(order.cash)}} · 积分抵扣 {{order.spentPoints}} 分</p><p v-if="!buyer">手续费 {{yuan(order.fee)}}（{{order.feeBps/100}}%） · 买家 #{{order.buyerId}} <button class="quiet" @click="viewBuyer(order)">查看买家好评率</button></p><p v-if="order.shippingRef">物流参考号：{{order.shippingRef}}</p><p v-if="order.completedAt">收货时间：{{localTime(order.completedAt)}} · 奖励 {{order.earnedPoints}} 积分（{{order.pointsReleased?'已处理':'待退货窗口结束'}}）</p><p v-if="order.returnReason" class="note">退货原因：{{order.returnReason}} <span v-if="order.returnRef">· 寄回参考号 {{order.returnRef}}</span></p><div class="row actions">
<template v-if="buyer"><button v-if="order.status==='SHIPPED'" @click="action(order,'/receipt')">确认收货</button><button v-if="canReturn(order)" class="outline" @click="open(order,'request')">申请退货</button><button v-if="order.status==='RETURN_APPROVED'" @click="open(order,'returnship')">填写寄回单号</button><button v-if="['COMPLETED','RETURN_REJECTED','RETURNED'].includes(order.status)" class="outline" @click="open(order,'review')">评价商品与服务</button></template>
<template v-else><button v-if="order.status==='PAID'" @click="open(order,'ship')">发货</button><template v-if="order.status==='RETURN_REQUESTED'"><button @click="action(order,'/return/decision',{approved:true})">同意退货</button><button class="outline" @click="action(order,'/return/decision',{approved:false})">拒绝退货</button></template><button v-if="order.status==='RETURN_SHIPPED'" @click="action(order,'/return/receipt')">收到退货并退款</button><button v-if="order.completedAt" class="outline" @click="open(order,'purchaseReview')">评价购买行为</button><button v-if="order.status.startsWith('RETURN')" class="outline" @click="open(order,'returnReview')">评价退货行为</button></template>
</div></article></div>
<p v-if="loading" class="empty" role="status">正在加载订单…</p>
<p v-else-if="!visibleOrders.length" class="empty" role="status">{{filter==='all'?'还没有订单。':'暂无「'+selectedGroup.label+'」的订单。'}}</p>
<div v-if="active" class="modalback" @click.self="active=null"><form class="modal stack" @submit.prevent="submit"><div class="row spread"><h2>{{({ship:'发货',request:'申请退货',returnship:'寄回商品',review:'评价商品与服务',purchaseReview:'评价购买行为',returnReview:'评价退货行为'})[mode]}}</h2><button type="button" class="quiet" @click="active=null">关闭</button></div><template v-if="['review','purchaseReview','returnReview'].includes(mode)"><label>五星评分<select v-model.number="review.stars"><option v-for="n in 5" :key="n" :value="n">{{n}} 星</option></select></label><label v-if="buyer">商家服务态度<select v-model.number="review.serviceStars"><option v-for="n in 5" :key="n" :value="n">{{n}} 星</option></select></label><label>评价内容<textarea v-model.trim="review.content" required maxlength="1000"></textarea></label></template><label v-else>{{mode==='request'?'退货原因':'物流参考号'}}<textarea v-model.trim="text" required :maxlength="mode==='request'?500:100"></textarea></label><button :disabled="busy">提交</button></form></div>
<div v-if="rating" class="modalback" @click.self="rating=null"><section class="modal"><h2>{{rating.name}} · 买家口碑</h2><p>{{rating.rating.count}} 条商家评价 · 好评率 {{rating.rating.goodRate===null?'暂无':rating.rating.goodRate+'%'}}</p><button @click="rating=null">关闭</button></section></div>
</template>

<style scoped>
.order-filters { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 16px; }
.order-count { display: inline-block; min-width: 22px; margin-left: 6px; padding: 1px 5px; border-radius: 12px; background: var(--leaf); color: var(--deep); font-size: .78em; }
@media (max-width: 520px) { .order-filters button { padding: 6px 10px; } }
</style>
