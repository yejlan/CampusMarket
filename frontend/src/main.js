import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from './App.vue'
import Catalog from './views/Catalog.vue'
import Product from './views/Product.vue'
import Auth from './views/Auth.vue'
import Buyer from './views/Buyer.vue'
import Orders from './views/Orders.vue'
import Merchant from './views/Merchant.vue'
import Admin from './views/Admin.vue'
import Profile from './views/Profile.vue'
import { clearSession, notice, refresh, session } from './api'
import './style.css'
const routes = [
  { path: '/', component: Catalog }, { path: '/shops/:shop', component: Catalog }, { path: '/products/:id', component: Product },
  { path: '/login', component: Auth }, { path: '/register', component: Auth }, { path: '/cart', component: Buyer, meta: { roles: ['BUYER'] } },
  { path: '/orders', component: Orders, meta: { roles: ['BUYER','MERCHANT'] } }, { path: '/me', component: Profile, meta: { roles: ['BUYER','MERCHANT','ADMIN'] } },
  { path: '/merchant', component: Merchant, meta: { roles: ['MERCHANT'] } }, { path: '/admin', component: Admin, meta: { roles: ['ADMIN'] } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]
const router = createRouter({ history: createWebHashHistory(), routes, scrollBehavior: () => ({ top: 0 }) })
try { await refresh() } catch { clearSession() }
router.beforeEach(to => {
  notice.value = ''
  if (!to.meta.roles) return true
  if (!session.profile) return { path: '/login', query: { next: to.fullPath } }
  return to.meta.roles.includes(session.profile.role) || '/'
})
createApp(App).use(router).mount('#app')
