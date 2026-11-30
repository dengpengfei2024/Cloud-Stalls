<template>
  <div class="c-container c-page">
    <section class="profile-hero">
      <div class="profile-avatar">{{ (auth.user?.nickname || '摊').slice(0, 1) }}</div>
      <div class="grow">
        <div class="c-page-title">{{ auth.user?.nickname || '摊友' }}</div>
        <p class="muted small" style="margin-top: 6px">
          {{ auth.user?.phone || '—' }} · {{ roleLabel }}
        </p>
      </div>
      <button class="c-btn c-btn-outline c-btn-sm" type="button" @click="editVisible = true">编辑资料</button>
    </section>

    <div class="profile-stats">
      <div><strong>{{ stats.orders }}</strong><span>订单</span></div>
      <div><strong>{{ stats.coupons }}</strong><span>优惠券</span></div>
      <div><strong>{{ stats.posts }}</strong><span>笔记</span></div>
      <div><strong>{{ stats.follows }}</strong><span>关注</span></div>
    </div>

    <div class="profile-grid">
      <section class="c-card">
        <div class="panel-kicker">QUICK LINKS</div>
        <div class="quick-list">
          <button type="button" @click="router.push('/orders')"><span>我的订单</span><span>→</span></button>
          <button type="button" @click="router.push('/coupons')"><span>我的优惠券</span><span>→</span></button>
          <button type="button" @click="router.push('/posts')"><span>打卡笔记</span><span>→</span></button>
          <button type="button" @click="router.push('/home')"><span>继续逛夜市</span><span>→</span></button>
        </div>
      </section>

      <section class="c-card">
        <div class="panel-kicker">ACCOUNT</div>
        <div class="kv"><span>手机号</span><strong>{{ auth.user?.phone || '—' }}</strong></div>
        <div class="kv"><span>角色</span><strong>{{ roleLabel }}</strong></div>
        <div class="kv"><span>用户 ID</span><strong class="mono">{{ auth.user?.id }}</strong></div>
        <div class="kv"><span>注册方式</span><strong>手机号验证码</strong></div>
        <button class="c-btn c-btn-outline full" type="button" style="margin-top: 16px" @click="logout">退出登录</button>
      </section>
    </div>

    <el-dialog v-model="editVisible" title="编辑资料" width="420px">
      <el-form label-position="top">
        <el-form-item label="昵称">
          <el-input v-model="form.nickname" maxlength="20" placeholder="给自己起个名字" />
        </el-form-item>
        <el-form-item label="头像 URL（可选）">
          <el-input v-model="form.avatar" placeholder="https://..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="c-btn c-btn-outline c-btn-sm" type="button" @click="editVisible = false">取消</button>
        <button class="c-btn c-btn-primary c-btn-sm" type="button" :disabled="saving" @click="saveProfile">保存</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi, couponApi, followApi, orderApi, postApi } from '../../api'
import { useAuthStore } from '../../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const stats = reactive({ orders: 0, coupons: 0, posts: 0, follows: 0 })
const editVisible = ref(false)
const saving = ref(false)
const form = reactive({ nickname: '', avatar: '' })
const roleLabel = computed(() => ({
  1: '平台管理员',
  2: '运营方管理员',
  3: '摊主',
  4: '消费者'
}[auth.user?.userType] || '消费者'))

async function loadStats() {
  const [orders, coupons, posts, follows] = await Promise.allSettled([
    orderApi.page({ page: 1, size: 1 }),
    couponApi.mine(),
    postApi.mine({ page: 1, size: 1 }),
    followApi.list()
  ])
  if (orders.status === 'fulfilled') stats.orders = orders.value.data?.total || 0
  if (coupons.status === 'fulfilled') stats.coupons = (coupons.value.data || []).length
  if (posts.status === 'fulfilled') stats.posts = posts.value.data?.total || 0
  if (follows.status === 'fulfilled') stats.follows = (follows.value.data || []).length
}

async function saveProfile() {
  if (!form.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  saving.value = true
  try {
    await authApi.updateProfile({ nickname: form.nickname.trim(), avatar: form.avatar.trim() || null })
    await auth.refreshProfile()
    editVisible.value = false
    ElMessage.success('资料已更新')
  } finally {
    saving.value = false
  }
}

async function logout() {
  await auth.logout()
  router.push('/home')
}

onMounted(async () => {
  await auth.refreshProfile()
  form.nickname = auth.user?.nickname || ''
  form.avatar = auth.user?.avatar || ''
  await loadStats()
})
</script>

<style scoped>
.profile-hero {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 14px 0 26px;
  border-bottom: 1px solid var(--line);
}
.profile-avatar {
  width: 76px;
  height: 76px;
  border-radius: 24px;
  background: linear-gradient(135deg, #7c1f2d, #b45a63);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  font-weight: 800;
  flex: 0 0 auto;
}
.profile-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 20px 0;
}
.profile-stats div {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.profile-stats strong {
  font-family: var(--font-mono);
  font-size: 26px;
  font-weight: 500;
  line-height: 1.1;
}
.profile-stats span {
  color: var(--muted);
  font-size: 11px;
}
.profile-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}
.quick-list {
  display: flex;
  flex-direction: column;
}
.quick-list button {
  border: 0;
  border-bottom: 1px solid var(--line);
  background: transparent;
  padding: 14px 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: var(--ink);
  font-size: 13px;
  cursor: pointer;
}
.quick-list button:last-child { border-bottom: 0; }
.quick-list button:hover { color: var(--wine); }
.kv {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 0;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
}
.kv:last-of-type { border-bottom: 0; }
.kv span { color: var(--muted); }
@media (max-width: 760px) {
  .profile-stats { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .profile-grid { grid-template-columns: 1fr; }
}
</style>