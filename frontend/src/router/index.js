import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

import ConsumerLayout from '../layouts/ConsumerLayout.vue'
import ConsoleLayout from '../layouts/ConsoleLayout.vue'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: ConsumerLayout,
    children: [
      { path: '', redirect: '/home' },
      { path: 'home', name: 'home', component: () => import('../views/consumer/Home.vue'), meta: { title: '首页' } },
      { path: 'markets', name: 'markets', component: () => import('../views/consumer/MarketList.vue'), meta: { title: '逛市集' } },
      { path: 'markets/:id', name: 'market-detail', component: () => import('../views/consumer/MarketDetail.vue'), meta: { title: '市集详情' } },
      { path: 'stalls/:id', name: 'stall-detail', component: () => import('../views/consumer/StallDetail.vue'), meta: { title: '摊位详情' } },
      { path: 'search', name: 'search', component: () => import('../views/consumer/Search.vue'), meta: { title: '搜索' } },
      { path: 'posts', name: 'posts', component: () => import('../views/consumer/PostFeed.vue'), meta: { title: '打卡笔记' } },
      { path: 'coupons', name: 'coupons', component: () => import('../views/consumer/CouponCenter.vue'), meta: { title: '领券中心', auth: true } },
      { path: 'orders', name: 'orders', component: () => import('../views/consumer/OrderList.vue'), meta: { title: '我的订单', auth: true } },
      { path: 'orders/:orderNo', name: 'order-detail', component: () => import('../views/consumer/OrderDetail.vue'), meta: { title: '订单详情', auth: true } },
      { path: 'me', name: 'me', component: () => import('../views/consumer/Profile.vue'), meta: { title: '个人中心', auth: true } }
    ]
  },
  {
    path: '/merchant',
    component: ConsoleLayout,
    meta: { role: 'merchant', portal: 'merchant' },
    children: [
      { path: '', redirect: '/merchant/dashboard' },
      { path: 'dashboard', component: () => import('../views/merchant/Dashboard.vue'), meta: { title: '经营概览', role: 'merchant', portal: 'merchant', auth: true } },
      { path: 'orders', component: () => import('../views/merchant/Orders.vue'), meta: { title: '订单工作台', role: 'merchant', portal: 'merchant', auth: true } },
      { path: 'products', component: () => import('../views/merchant/Products.vue'), meta: { title: '商品管理', role: 'merchant', portal: 'merchant', auth: true } },
      { path: 'slots', component: () => import('../views/merchant/Slots.vue'), meta: { title: '时段产能', role: 'merchant', portal: 'merchant', auth: true } },
      { path: 'finance', component: () => import('../views/merchant/Finance.vue'), meta: { title: '资金与退款', role: 'merchant', portal: 'merchant', auth: true } },
      { path: 'stall', component: () => import('../views/merchant/Stall.vue'), meta: { title: '摊位与出摊', role: 'merchant', portal: 'merchant', auth: true } },
      { path: 'marketing', component: () => import('../views/merchant/Marketing.vue'), meta: { title: '券与活动', role: 'merchant', portal: 'merchant', auth: true } }
    ]
  },
  {
    path: '/admin',
    component: ConsoleLayout,
    meta: { role: 'admin', portal: 'admin' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', component: () => import('../views/admin/Dashboard.vue'), meta: { title: '经营看板', role: 'admin', portal: 'admin', auth: true } },
      { path: 'markets', component: () => import('../views/admin/Markets.vue'), meta: { title: '市集与区域', role: 'admin', portal: 'admin', auth: true } },
      { path: 'stalls', component: () => import('../views/admin/Stalls.vue'), meta: { title: '摊位管理', role: 'admin', portal: 'admin', auth: true } },
      { path: 'audits', component: () => import('../views/admin/Audits.vue'), meta: { title: '入驻审核', role: 'admin', portal: 'admin', auth: true } },
      { path: 'posts', component: () => import('../views/admin/Posts.vue'), meta: { title: '内容审核', role: 'admin', portal: 'admin', auth: true } },
      { path: 'finance', component: () => import('../views/admin/Finance.vue'), meta: { title: '资金与退款', role: 'admin', portal: 'admin', auth: true } },
      { path: 'credit', component: () => import('../views/admin/Credit.vue'), meta: { title: '信用治理', role: 'admin', portal: 'admin', auth: true } }
    ]
  },
  {
    path: '/ops',
    component: ConsoleLayout,
    meta: { role: 'admin', portal: 'ops' },
    children: [
      { path: '', redirect: '/ops/dashboard' },
      { path: 'dashboard', component: () => import('../views/ops/Dashboard.vue'), meta: { title: '运行总览', role: 'admin', portal: 'ops', auth: true } },
      { path: 'metrics', component: () => import('../views/ops/Metrics.vue'), meta: { title: '指标采集', role: 'admin', portal: 'ops', auth: true } },
      { path: 'slow-sql', component: () => import('../views/ops/SlowSql.vue'), meta: { title: '慢 SQL 诊断', role: 'admin', portal: 'ops', auth: true } },
      { path: 'knowledge', component: () => import('../views/ops/Knowledge.vue'), meta: { title: '运维知识库', role: 'admin', portal: 'ops', auth: true } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.auth && !auth.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const role = to.meta.role
  if (role === 'merchant' && !auth.isMerchant) {
    return auth.homePath
  }
  if (role === 'admin' && !auth.isAdmin) {
    return auth.homePath
  }
  if (to.path === '/login' && auth.isLogin) {
    return auth.homePath
  }
  return true
})

export default router