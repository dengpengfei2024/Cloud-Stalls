<template>
  <div class="c-shell">
    <header class="c-topbar">
      <div class="c-topbar-inner">
        <div class="c-brand" @click="router.push('/home')">
          <span class="c-brand-mark">云上小摊</span>
          <span class="c-brand-sub">Night Market</span>
        </div>
        <nav class="c-nav">
          <router-link to="/home">首页</router-link>
          <router-link to="/markets">逛市集</router-link>
          <router-link to="/search">搜索</router-link>
          <router-link to="/posts">打卡笔记</router-link>
          <router-link to="/coupons">领券中心</router-link>
        </nav>
        <div class="c-top-actions">
          <form class="c-search" @submit.prevent="goSearch">
            <span class="muted">⌕</span>
            <input v-model="keyword" placeholder="搜柠檬茶、烧烤、手作…" aria-label="搜索商品" />
          </form>
          <template v-if="auth.isLogin">
            <el-dropdown trigger="click">
              <button class="c-btn c-btn-outline c-btn-sm" type="button">
                {{ auth.user?.nickname || '我的' }}
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="router.push('/me')">个人中心</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/orders')">我的订单</el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <button v-else class="c-btn c-btn-primary c-btn-sm" type="button" @click="router.push('/login')">
            登录 / 注册
          </button>
        </div>
      </div>
    </header>

    <main>
      <router-view />
    </main>

    <footer class="c-container" style="padding-top: 52px; padding-bottom: 30px">
      <div class="row-between wrap" style="border-top: 1px solid var(--line); padding-top: 20px">
        <div class="tiny muted">云上小摊 · 把夜市的烟火气装进手机里</div>
        <div class="tiny muted">Demo 环境 · 支付与短信均为模拟</div>
      </div>
    </footer>

    <nav class="c-bottom-nav">
      <router-link to="/home"><span class="bn-icon">⌂</span>首页</router-link>
      <router-link to="/markets"><span class="bn-icon">▦</span>市集</router-link>
      <router-link to="/orders"><span class="bn-icon">≡</span>订单</router-link>
      <router-link to="/posts"><span class="bn-icon">✎</span>笔记</router-link>
      <router-link to="/me"><span class="bn-icon">◯</span>我的</router-link>
    </nav>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const keyword = ref('')

function goSearch() {
  router.push({ path: '/search', query: keyword.value ? { keyword: keyword.value } : {} })
}

async function handleLogout() {
  await auth.logout()
  router.push('/home')
}
</script>

<style scoped>
.c-search {
  max-width: 280px;
}
@media (max-width: 860px) {
  .c-top-actions .c-search { display: none; }
}
</style>