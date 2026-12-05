import axios from 'axios'
import { reactive, ref } from 'vue'
export const session = reactive({ token: sessionStorage.getItem('market.token'), profile: null })
export const notice = ref('')
export const api = axios.create({ baseURL: '/api', timeout: 15000 })
api.interceptors.request.use(config => {
  if (session.token) config.headers.Authorization = 'Bearer ' + session.token
  return config
})
export function clearSession() { sessionStorage.removeItem('market.token'); session.token = null; session.profile = null }
export function login(data) {
  session.token = data.token; session.profile = data.profile; sessionStorage.setItem('market.token', data.token)
}
export async function call(method, url, data) {
  const result = await api.request({ method, url, data })
  return result.data.data
}
export async function refresh() { if (session.token) session.profile = await call('get', '/me') }
export async function run(action, success) {
  notice.value = ''
  try { const result = await action(); if (success) notice.value = success; return result }
  catch (error) {
    if (error.response?.status === 401 && session.token) clearSession()
    notice.value = error.response?.data?.message || error.message || '请求失败'
  }
}
export async function upload(file) {
  const body = new FormData(); body.append('image', file)
  return (await call('post', '/images', body)).path
}
export const yuan = cents => '¥' + ((cents ?? 0) / 100).toFixed(2)
export const pics = images => images?.split(',').filter(Boolean) || []
export const localTime = utc => utc ? new Date(utc + 'Z').toLocaleString('zh-CN') : '—'
export const labels = { BUYER:'普通用户', MERCHANT:'商家', ADMIN:'管理员', ACTIVE:'正常', DELETED:'已删除', PENDING:'待审核', REJECTED:'已拒绝', DRAFT:'草稿', OFFLINE:'已下架', PUBLISHED:'已发布', LOCKED:'库存锁定', COMPLETED:'已完成', RETURNED:'已退货', PAID:'待发货', SHIPPED:'待收货', RETURN_REQUESTED:'退货待审核', RETURN_APPROVED:'待寄回', RETURN_SHIPPED:'退货在途', RETURN_REJECTED:'退货已拒绝', RECHARGE:'充值', ESCROW:'付款托管', SETTLEMENT:'结算到账', RETURN_REVERSAL:'退货冲销', REFUND:'退款', REWARD:'消费积分' }
