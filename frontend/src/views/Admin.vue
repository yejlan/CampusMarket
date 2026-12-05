<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api, call, labels, localTime, pics, run, upload, yuan } from '../api'
import Blocks from '../components/Blocks.vue'
const route=useRoute()
const groups=[
  {title:'审核中心',tabs:[['registrations','注册审核'],['products','商品审核']]},
  {title:'用户与风控',tabs:[['members','用户管理'],['blocks','买家黑名单']]},
  {title:'平台运营',tabs:[['banners','首页轮播'],['fees','手续费等级']]}
]
const tab=computed(()=>{
  const key=route.query.tab
  if(key==='members' && route.query.status==='PENDING')return 'registrations'
  return groups.some(group=>group.tabs.some(([name])=>name===key))?key:'registrations'
})
const members=ref([]),products=ref([]),banners=ref([]),fees=ref([]),account=ref(null),modal=ref(''),target=ref(null),metrics=ref(null),documentUrl=ref(''),busy=ref(false),value=ref(1)
const isRegistration=computed(()=>tab.value==='registrations')
const pendingMembers=computed(()=>members.value.filter(member=>member.status==='PENDING'))
const pendingBuyers=computed(()=>pendingMembers.value.filter(member=>member.profile.role==='BUYER').length)
const registrationRole=ref(''),memberRole=ref('')
const memberStatus=ref(['ACTIVE','REJECTED','DELETED'].includes(route.query.status)?route.query.status:'')
const visibleMembers=computed(()=>{
  if(isRegistration.value)return pendingMembers.value.filter(member=>!registrationRole.value||member.profile.role===registrationRole.value)
  return members.value.filter(member=>member.status!=='PENDING'
    && (!memberRole.value||member.profile.role===memberRole.value)
    && (!memberStatus.value||member.status===memberStatus.value))
})
const profile=reactive({name:'',phone:'',email:'',city:'',gender:'其他',bankAccount:null})
const banner=reactive({id:null,title:'',imagePath:'',productId:null,merchantId:null,sortOrder:0,enabled:true})
async function load(){
  const [users,pending,configured,levels,totals]=await Promise.all([call('get','/admin/members'),call('get','/admin/products'),call('get','/admin/banners'),call('get','/admin/fees'),call('get','/admin/account')])
  members.value=users;products.value=pending;banners.value=configured;fees.value=levels;account.value=totals
}
onMounted(()=>run(load))
function act(method,path,data){return run(async()=>{await call(method,path,data);await load()},'操作成功')}
function open(person,kind){target.value=person;modal.value=kind;value.value=kind==='recharge'?100:kind==='ban'?24:person.merchantLevel||1;if(kind==='edit')Object.assign(profile,{name:person.name,phone:person.phone,email:person.email,city:person.city,gender:person.gender,bankAccount:null});if(kind==='level')run(async()=>{metrics.value=await call('get','/admin/merchants/'+person.id+'/metrics')})}
async function save(){busy.value=true;try{await run(async()=>{const id=target.value.id;if(modal.value==='edit')await call('put','/admin/members/'+id,profile);if(modal.value==='recharge')await call('post','/admin/members/'+id+'/recharges',{cents:Math.round(value.value*100)});if(modal.value==='level')await call('put','/admin/merchants/'+id+'/level',{level:value.value});if(modal.value==='ban')await call('put','/admin/merchants/'+id+'/ban',{hours:value.value});modal.value='';await load()},'已保存')}finally{busy.value=false}}
function closeDocument(){if(documentUrl.value)URL.revokeObjectURL(documentUrl.value);documentUrl.value=''}
onBeforeUnmount(closeDocument)
function document(person,kind){run(async()=>{closeDocument();const result=await api.get('/admin/members/'+person.id+'/documents/'+kind,{responseType:'blob'});documentUrl.value=URL.createObjectURL(result.data)})}
function editBanner(row){Object.assign(banner,row||{id:null,title:'',imagePath:'',productId:null,merchantId:null,sortOrder:0,enabled:true})}
async function image(event){if(!event.target.files[0])return;busy.value=true;try{await run(async()=>{banner.imagePath=await upload(event.target.files[0])})}finally{busy.value=false;event.target.value=''}}
async function saveBanner(){busy.value=true;try{await run(async()=>{await call(banner.id?'put':'post','/admin/banners'+(banner.id?'/'+banner.id:''),{...banner,productId:banner.productId||null,merchantId:banner.merchantId||null});editBanner();await load()},'轮播已保存')}finally{busy.value=false}}
function remove(member){if(confirm('确认逻辑删除 '+member.name+'？历史订单和财务流水将保留。'))act('delete','/admin/members/'+member.id)}
</script>
<template><div class="pagehead"><span class="eyebrow">CAMPUS CONTROL ROOM</span><h1>平台管理后台</h1><p>审核每份信任，守护每笔交易。</p></div><section class="metrics"><article class="metric"><small>系统托管账户（含积分补贴）</small><strong>{{yuan(account?.escrow)}}</strong></article><article class="metric"><small>累计净手续费</small><strong>{{yuan(account?.fees)}}</strong></article><article class="metric"><small>当前待审商品</small><strong>{{products.length}}</strong></article></section>
<nav class="management-nav" aria-label="后台功能">
  <div v-for="group in groups" :key="group.title" class="management-group">
    <span class="eyebrow">{{group.title}}</span>
    <div class="actions">
      <RouterLink v-for="[key,label] in group.tabs" :key="key" :to="{query:{tab:key}}" custom v-slot="{href,navigate}">
        <a :href="href" class="button" :class="{outline:tab!==key}" :aria-current="tab===key?'page':undefined" @click="navigate">
          {{label}}<span v-if="key==='registrations' || key==='products'" class="nav-count">{{key==='registrations'?pendingMembers.length:products.length}}</span>
        </a>
      </RouterLink>
    </div>
  </div>
</nav>
<section v-if="isRegistration || tab==='members'" class="panel">
  <div class="sectionhead management-heading">
    <div>
      <h2>{{isRegistration?'注册审核':'用户管理'}}</h2>
      <p class="muted">{{isRegistration?'审核新买家与商家的注册申请。商家申请可查看执照和身份材料。':'管理已处理注册申请的账号，按角色与账号状态筛选。'}}</p>
    </div>
    <div class="actions">
      <select v-if="isRegistration" v-model="registrationRole" aria-label="申请角色">
        <option value="">全部申请</option><option value="BUYER">买家申请</option><option value="MERCHANT">商家申请</option>
      </select>
      <template v-else>
        <select v-model="memberRole" aria-label="账号角色">
          <option value="">全部角色</option><option value="BUYER">买家</option><option value="MERCHANT">商家</option>
        </select>
        <select v-model="memberStatus" aria-label="账号状态">
          <option value="">全部状态</option><option value="ACTIVE">正常</option><option value="REJECTED">已拒绝</option><option value="DELETED">已删除</option>
        </select>
      </template>
    </div>
  </div>
  <p v-if="isRegistration" class="note">买家申请 {{pendingBuyers}} 条 · 商家申请 {{pendingMembers.length-pendingBuyers}} 条</p>
  <div v-if="visibleMembers.length" class="table-scroll">
    <table>
      <thead><tr><th>账号</th><th>角色 / 状态</th><th>{{isRegistration?'联系方式':'钱包 / 联系方式'}}</th><th>{{isRegistration?'审核操作':'管理操作'}}</th></tr></thead>
      <tbody>
        <tr v-for="member in visibleMembers" :key="member.profile.id">
          <td><b>#{{member.profile.id}} {{member.profile.name}}</b><small class="block">账号 {{member.profile.loginId}}</small></td>
          <td>
            {{labels[member.profile.role]}} / {{labels[member.status]}}
            <template v-if="!isRegistration && member.profile.role==='MERCHANT'">
              <small class="block">等级 {{member.profile.merchantLevel}} · {{member.profile.shopClosed?'店铺关闭':'店铺开放'}}</small>
              <small v-if="member.profile.bannedUntil" class="block">发布限制至 {{localTime(member.profile.bannedUntil)}}</small>
            </template>
          </td>
          <td><span v-if="!isRegistration">{{yuan(member.profile.balance)}}</span><small class="block">{{member.profile.phone}} / {{member.profile.email || '未填写邮箱'}}</small></td>
          <td>
            <div class="actions">
              <template v-if="member.documents">
                <button class="quiet" @click="document(member.profile,'license')">执照</button>
                <button class="quiet" @click="document(member.profile,'identity')">身份证</button>
              </template>
              <template v-if="isRegistration">
                <button @click="act('put','/admin/members/'+member.profile.id+'/approval',{approved:true})">通过</button>
                <button class="outline" @click="act('put','/admin/members/'+member.profile.id+'/approval',{approved:false})">拒绝</button>
              </template>
              <template v-else-if="member.status!=='DELETED'">
                <button class="outline" @click="open(member.profile,'edit')">修改</button>
                <button v-if="member.status==='ACTIVE'" class="outline" @click="open(member.profile,'recharge')">充值</button>
                <button class="quiet danger" @click="remove(member.profile)">删除</button>
                <template v-if="member.profile.role==='MERCHANT' && member.status==='ACTIVE'">
                  <button class="outline" @click="open(member.profile,'level')">调等级</button>
                  <button class="outline" @click="open(member.profile,'ban')">限时封禁发布</button>
                  <button class="outline" @click="act('put','/admin/merchants/'+member.profile.id+'/closure',{enabled:!member.profile.shopClosed})">{{member.profile.shopClosed?'重开店铺':'关闭并全部下架'}}</button>
                </template>
              </template>
            </div>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
  <p v-else class="empty">{{isRegistration?'没有符合筛选条件的待审核申请。':'没有符合筛选条件的用户。'}}</p>
</section>
<section v-if="tab==='products'" class="stack"><div class="sectionhead management-heading"><div><h2>商品审核</h2><p class="muted">检查待发布商品的价格、描述和图片。</p></div><span class="badge">{{products.length}} 件待审核</span></div><article v-for="product in products" :key="product.id" class="panel"><div class="row spread"><div><h3>#{{product.id}} {{product.name}}</h3><p>商家 #{{product.merchantId}} · {{product.category}} · {{product.conditionGrade}} · {{yuan(product.price)}} / 原价 {{yuan(product.originalPrice)}} · 库存 {{product.stock}}</p><p>{{product.dimensions}} · {{product.negotiable?'允许议价':'不议价'}}</p><p>{{product.instructions}}</p></div><div class="row"><button @click="act('put','/admin/products/'+product.id+'/approval',{approved:true})">通过发布</button><button class="outline" @click="act('put','/admin/products/'+product.id+'/approval',{approved:false})">拒绝</button></div></div><div class="thumbnails"><a v-for="pic in pics(product.images)" :key="pic" :href="pic" target="_blank" rel="noopener"><img :src="pic" alt="商品审核照片"></a></div></article><p v-if="!products.length" class="empty">没有待审核商品。</p></section>
<section v-if="tab==='banners'" class="stack"><form class="panel stack" @submit.prevent="saveBanner"><h2>{{banner.id?'编辑轮播 #'+banner.id:'新增首页轮播'}}</h2><div class="fields"><label>标题<input v-model.trim="banner.title" required maxlength="100"></label><label>排序<input v-model.number="banner.sortOrder" type="number" min="0" max="10000" required></label><label>广告商品 ID（可空）<input v-model.number="banner.productId" type="number" min="1"></label><label>推荐商家 ID（与商品只选一个）<input v-model.number="banner.merchantId" type="number" min="1"></label><label>轮播图片<input type="file" accept="image/png,image/jpeg" @change="image"></label><label class="check"><input v-model="banner.enabled" type="checkbox">启用展示</label></div><img v-if="banner.imagePath" class="banner-preview" :src="banner.imagePath" alt="轮播预览"><div class="row"><button :disabled="busy||!banner.imagePath">保存轮播</button><button class="outline" type="button" @click="editBanner()">清空表单</button></div></form><article v-for="row in banners" :key="row.id" class="panel row spread"><span>#{{row.id}} {{row.title}} · 排序 {{row.sortOrder}} · {{row.enabled?'启用':'停用'}}</span><div class="row"><button class="outline" @click="editBanner(row)">编辑</button><button class="quiet danger" @click="act('delete','/admin/banners/'+row.id)">删除</button></div></article></section>
<Blocks v-if="tab==='blocks'" />
<section v-if="tab==='fees'" class="panel"><h2>15 级商家手续费配置</h2><p>订单保存下单时的费率快照，调级不影响既有订单。买家不额外支付手续费。</p><p class="note">需求仅给出 1–5 级费率；6–15 级为本项目明确补充的实验规则，详见部署与设计文档。</p><div class="fee-grid"><div v-for="fee in fees" :key="fee.id"><small>LEVEL {{fee.id}}</small><h3>{{fee.basisPoints/100}}%</h3></div></div></section>
<div v-if="modal" class="modalback" @click.self="modal=''"><form class="modal stack" @submit.prevent="save"><div class="row spread"><h2>{{({edit:'修改用户资料',recharge:'模拟充值',level:'设置商家等级',ban:'封禁新商品发布'})[modal]}}</h2><button type="button" class="quiet" @click="modal=''">关闭</button></div><p>#{{target.id}} {{target.name}}</p><template v-if="modal==='edit'"><label>姓名<input v-model.trim="profile.name" required maxlength="60"></label><label>手机号<input v-model="profile.phone" pattern="[0-9]{7,20}" required></label><label>邮箱<input v-model="profile.email" type="email"></label><label>城市<input v-model="profile.city" maxlength="60"></label><label>性别<select v-model="profile.gender"><option>男</option><option>女</option><option>其他</option></select></label><label>替换模拟银行卡（留空不修改）<input :value="profile.bankAccount" pattern="[0-9]{16}" @input="profile.bankAccount=$event.target.value||null"></label></template><template v-else><p v-if="modal==='level' && metrics">历史净交易额 {{yuan(metrics.gross)}} · 订单 {{metrics.orders}} 笔 · 服务好评率 {{metrics.service.goodRate===null?'暂无':metrics.service.goodRate+'%'}}</p><label>{{modal==='recharge'?'充值金额（元）':modal==='level'?'商家等级 1–15':'封禁时长（小时）'}}<input v-model.number="value" type="number" :min="modal==='recharge'?0.01:1" :max="modal==='level'?15:modal==='ban'?8760:1000000" :step="modal==='recharge'?0.01:1" required></label></template><button :disabled="busy">保存</button></form></div>
<div v-if="documentUrl" class="modalback" @click.self="closeDocument"><section class="modal"><img class="document-image" :src="documentUrl" alt="仅管理员可见的注册审核材料"><button @click="closeDocument">关闭材料</button></section></div>
</template>

<style scoped>
.management-nav { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; margin-bottom: 19px; }
.management-group { padding: 12px 14px; border: 1px solid var(--line); border-radius: 10px; background: var(--panel); }
.management-group .eyebrow { margin-bottom: 9px; color: var(--muted); }
.nav-count { display: inline-block; min-width: 22px; margin-left: 6px; border-radius: 12px; background: var(--leaf); color: var(--deep); text-align: center; padding: 1px 5px; font-size: .75em; }
.management-heading { margin-top: 3px; }
.management-heading p { margin-bottom: 0; }
@media (max-width: 740px) { .management-nav { grid-template-columns: 1fr; } }
</style>
