<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { call, login, run } from '../api'
const route=useRoute(), router=useRouter(), isRegister=route.path==='/register'
const form=reactive({loginId:'',password:'',role:'BUYER',name:'',phone:'',email:'',city:'',gender:'其他',bankAccount:'',captchaCode:''})
const captcha=ref(null), license=ref(null), identity=ref(null), busy=ref(false)
async function newCaptcha(){ captcha.value=await call('post','/captchas'); form.captchaCode='' }
onMounted(()=>{if(isRegister)run(newCaptcha)})
async function submit(){
  busy.value=true
  try {
    if(!isRegister) return await run(async()=>{
      login(await call('post','/sessions',{loginId:form.loginId,password:form.password}));
      await router.push(typeof route.query.next==='string' && route.query.next.startsWith('/') ? route.query.next : '/me')
    },'欢迎回来')
    await run(async()=>{
      const body=new FormData()
      body.append('registration',new Blob([JSON.stringify({...form,captchaId:captcha.value?.id,email:form.email||null,city:form.city||null})],{type:'application/json'}))
      if(form.role==='MERCHANT'){body.append('license',license.value);body.append('identity',identity.value)}
      try{await call('post','/registrations',body)}catch(error){try{await newCaptcha()}catch{} throw error}
      await router.push('/login')
    },'提交成功，请等待管理员审核')
  }finally{busy.value=false}
}
</script>
<template><section class="authscreen">
  <aside class="poster"><span class="eyebrow">课间集 · 会员通道</span><h1>闲置不压箱，<br>好物再上场。</h1><p>让二手好物在校园里继续流转。</p></aside>
  <form class="panel stack" @submit.prevent="submit"><h2>{{isRegister?'申请加入':'登录课间集'}}</h2>
    <label>账号 ID<input v-model.trim="form.loginId" required maxlength="32" autocomplete="username" :pattern="isRegister?'[A-Za-z0-9_\-]{3,32}':undefined"></label>
    <label>密码<input v-model="form.password" type="password" :minlength="isRegister?8:1" maxlength="72" required :autocomplete="isRegister?'new-password':'current-password'"></label>
    <template v-if="isRegister">
      <label>申请角色<select v-model="form.role"><option value="BUYER">普通用户</option><option value="MERCHANT">商家</option></select></label>
      <div class="fields"><label>姓名<input v-model.trim="form.name" maxlength="60" required></label><label>性别<select v-model="form.gender"><option>其他</option><option>男</option><option>女</option></select></label>
      <label>手机号<input v-model="form.phone" pattern="[0-9]{7,20}" required inputmode="numeric"></label><label>银行账号（仅用模拟数据）<input v-model="form.bankAccount" pattern="[0-9]{16}" required inputmode="numeric"></label>
      <template v-if="form.role==='BUYER'"><label>邮箱<input v-model="form.email" type="email" required></label><label>城市<input v-model.trim="form.city" required maxlength="60"></label></template>
      <template v-else><label>营业执照图片<input type="file" required accept="image/png,image/jpeg" @change="license=$event.target.files[0]"></label><label>身份证图片<input type="file" required accept="image/png,image/jpeg" @change="identity=$event.target.files[0]"></label></template></div>
      <label>验证码<div class="row"><input v-model.trim="form.captchaCode" required maxlength="5"><button class="captcha" type="button" @click="run(newCaptcha)" title="刷新验证码"><img v-if="captcha" :src="captcha.image" alt="图片验证码，点击刷新"><span v-else>加载验证码</span></button></div></label>
    </template>
    <button :disabled="busy || (isRegister && !captcha)">{{isRegister?'提交审核':'登录'}}</button>
    <RouterLink :to="isRegister?'/login':'/register'">{{isRegister?'已有账号？去登录':'没有账号？申请注册'}}</RouterLink>
  </form>
</section></template>
