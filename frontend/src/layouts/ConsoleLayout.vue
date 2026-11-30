<template>
  <div class="console-shell">
    <aside class="console-side" :class="{ open: menuOpen }">
      <div class="console-brand">
        <div class="console-brand-title">云上小摊</div>
        <div class="console-brand-sub">{{ portalLabel }} / Console</div>
      </div>

      <nav class="console-nav">
        <div v-for="group in menus" :key="group.label" class="console-nav-group">
          <div class="console-nav-label">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            @click="menuOpen = false"
          >
            <span class="nav-dot"></span>
            <span>{{ item.label }}</span>
          </router-link>
        </div>
      </nav>

      <div class="console-side-foot">
        <div>{{ auth.user?.nickname || '演示账号' }}</div>
        <div>{{ auth.user?.phoneMasked || auth.user?.phone || '—' }}</div>
        <div style="margin-top: 10px">
          <button class="swiss-btn ghost" type="button" @click="router.push('/home')">← 回到 C 端</button>
        </div>
      </div>
    </aside>

    <div class="console-main">
      <header class="console-top">
        <div class="console-top-left">
          <button class="swiss-btn ghost" type="button" style="display: none" @click="menuOpen = !menuOpen">☰</button>
          <span class="console-eyebrow">{{ portalLabel }}</span>
          <span class="console-top-title">{{ route.meta.title || '工作台' }}</span>
        </div>
        <div class="console-top-actions">
          <span class="tiny muted mono">{{ today }}</span>
          <el-dropdown trigger="click">
            <button class="swiss-btn" type="button">{{ auth.user?.nickname || '账户' }} ▾</button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/home')">消费者首页</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="console-body">
        <router-view />
      </main>
    </div>

    <div
      v-if="menuOpen"
      class="console-mask"
      style="position: fixed; inset: 0; background: rgba(0, 0, 0, 0.18); z-index: 70; display: none"
      @click="menuOpen = false"
    ></div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const menuOpen = ref(false)

const portal = computed(() => route.meta.portal || 'admin')
const portalLabel = computed(() => ({ merchant: '摊贩端', admin: '管理端', ops: '运维端' }[portal.value] || '管理端'))
const today = new Date().toISOString().slice(0, 10)

const allMenus = {
  merchant: [
    { label: '经营', items: [
      { path: '/merchant/dashboard', label: '经营概览' },
      { path: '/merchant/orders', label: '订单工作台' },
      { path: '/merchant/finance', label: '资金与退款' }
    ] },
    { label: '供给', items: [
      { path: '/merchant/products', label: '商品管理' },
      { path: '/merchant/slots', label: '时段产能' },
      { path: '/merchant/stall', label: '摊位与出摊' }
    ] },
    { label: '增长', items: [
      { path: '/merchant/marketing', label: '券与活动' }
    ] }
  ],
  admin: [
    { label: '经营', items: [
      { path: '/admin/dashboard', label: '经营看板' },
      { path: '/admin/finance', label: '资金与退款' }
    ] },
    { label: '市集', items: [
      { path: '/admin/markets', label: '市集与区域' },
      { path: '/admin/stalls', label: '摊位管理' },
      { path: '/admin/audits', label: '入驻审核' }
    ] },
    { label: '治理', items: [
      { path: '/admin/posts', label: '内容审核' },
      { path: '/admin/credit', label: '信用治理' }
    ] }
  ],
  ops: [
    { label: '可观测', items: [
      { path: '/ops/dashboard', label: '运行总览' },
      { path: '/ops/metrics', label: '指标采集' },
      { path: '/ops/slow-sql', label: '慢 SQL 诊断' }
    ] },
    { label: '知识', items: [
      { path: '/ops/knowledge', label: '运维知识库' }
    ] }
  ]
}
const menus = computed(() => allMenus[portal.value] || allMenus.admin)

async function handleLogout() {
  await auth.logout()
  router.push('/login')
}
</script>

<style scoped>
@media (max-width: 960px) {
  .console-top-left .swiss-btn { display: inline-flex !important; }
  .console-mask { display: block !important; }
}
</style>