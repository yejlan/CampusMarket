<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { call, pics, run, yuan } from '../api'
const route=useRoute(),router=useRouter(),items=ref([]),banners=ref([]),shop=ref(null),term=ref(''),sort=ref('recent'),page=ref(1),slide=ref(0),loading=ref(false)
const defaults=[{id:'reuse',title:'课本、数码、生活好物，循环起来',theme:'reuse'},{id:'trust',title:'钱包模拟付款 · 平台托管交易',theme:'trust'}]
let timer
async function load(){loading.value=true;try{items.value=await call('get','/products?'+new URLSearchParams({term:term.value,sort:sort.value,page:page.value,...(route.params.shop?{shop:route.params.shop}:{})}))}finally{loading.value=false}}
function search(){page.value=1;run(load)}
onMounted(()=>run(async()=>{if(route.params.shop)shop.value=await call('get','/shops/'+route.params.shop);const configured=await call('get','/banners');banners.value=configured.length?configured:defaults;await load();timer=setInterval(()=>{slide.value=(slide.value+1)%Math.max(1,banners.value.length)},5000)}))
onUnmounted(()=>clearInterval(timer))
function openBanner(b){if(b.productId)router.push('/products/'+b.productId);else if(b.merchantId)router.push('/shops/'+b.merchantId);else scrollGoods()}
function scrollGoods(){document.getElementById('goods')?.scrollIntoView({behavior:'smooth'})}
</script>
<template>
  <section v-if="!shop" class="hero"><div><span class="eyebrow">好物循环 / 校园限定</span><h1>下一位主人，<br>也许就是你。</h1><p>淘一件心动好物，让闲置有新的故事。</p><button class="light" @click="scrollGoods">今天逛点什么 ↓</button></div><div class="orbit" aria-hidden="true"><span>RE<br>USE.</span><small>让好物继续发光</small></div></section>
  <section v-else class="shopbanner"><span class="eyebrow">校园店铺 · LEVEL {{shop.level}}</span><h1>{{shop.name}} 的好物铺</h1><p>服务好评率 {{shop.service.goodRate===null?'暂无评价':shop.service.goodRate+'%'}} · {{shop.closed?'店铺暂时关闭':'欢迎来逛'}}</p></section>
  <section v-if="!shop && banners.length" class="carousel" aria-label="首页推荐"><button class="carousel-card" :class="banners[slide].theme" @click="openBanner(banners[slide])"><img v-if="banners[slide].imagePath" :src="banners[slide].imagePath" alt=""><span>本周推荐<big>{{banners[slide].title}}</big></span></button><div class="dots"><button v-for="(b,index) in banners" :key="b.id" :class="{active:index===slide}" :aria-label="'第'+(index+1)+'张推荐'" @click="slide=index"></button></div></section>
  <section id="goods"><div class="sectionhead"><div><span class="eyebrow">THE MARKET</span><h2>{{shop?'店内好物':'逛逛校园好物'}}</h2></div><form class="search" @submit.prevent="search"><input v-model.trim="term" placeholder="搜索商品名称" aria-label="商品名称"><button>搜索</button></form></div>
  <div class="toolbar"><span>每一件闲置，都值得被重新发现。</span><select v-model="sort" aria-label="商品排序" @change="search"><option value="recent">最新上架</option><option value="priceAsc">价格从低到高</option><option value="priceDesc">价格从高到低</option><option value="sales">销量优先</option><option value="rating">好评率优先</option></select></div>
  <p v-if="loading" class="empty">正在挑选好物…</p><p v-else-if="!items.length" class="empty">暂时没有商品。商家发布并经管理员审核后将在这里展示。</p>
  <div v-else class="goods"><RouterLink v-for="item in items" :key="item.id" :to="'/products/'+item.id" class="good"><div class="good-image"><img :src="pics(item.images)[0]" :alt="item.name" loading="lazy"><span>{{item.conditionGrade}}</span></div><div class="good-body"><small>{{item.category}} / {{item.merchantName}}</small><h3>{{item.name}}</h3><div class="row spread"><b class="price">{{yuan(item.price)}}</b><del>{{yuan(item.originalPrice)}}</del></div><p>库存 {{item.stock}} · 已售 {{item.sales}} · {{item.reviewCount?item.goodRate+'% 好评':'暂无评价'}}</p></div></RouterLink></div>
  <div class="row pagination"><button class="outline" :disabled="page===1" @click="page--;run(load)">上一页</button><span>第 {{page}} 页</span><button class="outline" :disabled="items.length<24" @click="page++;run(load)">下一页</button></div></section>
</template>
