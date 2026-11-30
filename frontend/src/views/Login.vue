<template>
  <div class="login-page">
    <section class="login-visual">
      <div class="login-brand">云上小摊 · CLOUD STALLS</div>
      <div>
        <div class="login-kicker" style="color: #d9b98a">Night market, reimagined</div>
        <h1>把夜市的<br />烟火气<br />装进手机里。</h1>
        <p>
          市集、摊位、分时产能、下单、取餐与摊主履约，一套系统串起来。
          这是一个可交互的演示环境，所有支付与短信均为模拟。
        </p>
      </div>
      <div class="login-meta">
        <span>4 端体验</span>
        <span>分时产能</span>
        <span>退款闭环</span>
        <span>ES 搜索</span>
      </div>
    </section>

    <section class="login-panel">
      <div class="login-box">
        <div class="login-kicker">Demo Access</div>
        <div class="login-title">登录云上小摊</div>
        <p class="login-desc">选择演示身份，验证码会自动回显。首次进入建议从消费者开始。</p>

        <div class="demo-grid">
          <button
            v-for="account in accounts"
            :key="account.key"
            class="demo-account"
            :class="{ active: selected.key === account.key }"
            type="button"
            @click="selectAccount(account)"
          >
            <strong>{{ account.label }}</strong>
            <span>{{ account.phone }} · {{ account.hint }}</span>
          </button>
        </div>

        <el-form style="margin-top: 22px" @submit.prevent="submit">
          <el-form-item>
            <el-input v-model="form.phone" size="large" maxlength="11" placeholder="手机号" />
          </el-form-item>
          <el-form-item>
            <div class="row gap-8" style="width: 100%">
              <el-input v-model="form.code" size="large" maxlength="6" placeholder="6 位验证码" />
              <button class="c-btn c-btn-outline" type="button" :disabled="sending" style="height: 40px; min-width: 112px" @click="sendCode">
                {{ sending ? '发送中…' : countdown > 0 ? `${countdown}s` : '获取验证码' }}
              </button>
            </div>
          </el-form-item>
          <button class="c-btn c-btn-primary full" type="submit" :disabled="auth.loading" style="height: 46px">
            {{ auth.loading ? '登录中…' : '进入云上小摊' }}
          </button>
        </el-form>

        <div v-if="mockCode" class="code-hint">
          演示验证码：<strong>{{ mockCode }}</strong>（已自动填入，也可以手动输入）
        </div>
        <div class="login-note">
          消费者：逛市集、下单、领券、写笔记；摊主：接单、商品、时段、资金退款；管理员：市集、审核、看板；运维：指标、慢 SQL、知识库。
          <br />演示账号每次获取验证码有 60 秒限频。
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const accounts = [
  { key: 'consumer', label: '消费者 · 逛夜市', phone: '13800000021', hint: '下单 / 领券 / 笔记' },
  { key: 'merchant', label: '摊主 · 柠檬茶铺', phone: '13800000015', hint: '接单 / 商品 / 退款' },
  { key: 'admin', label: '运营 · 星港夜市', phone: '13800000002', hint: '看板 / 审核 / 资金' },
  { key: 'ops', label: '运维 · AIDBA', phone: '13800000001', hint: '指标 / 慢 SQL' }
]
const selected = ref(accounts[0])
const form = reactive({ phone: accounts[0].phone, code: '' })
const sending = ref(false)
const countdown = ref(0)
const mockCode = ref('')

let timer = null
function startCountdown() {
  countdown.value = 60
  clearInterval(timer)
  timer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) clearInterval(timer)
  }, 1000)
}

function selectAccount(account) {
  selected.value = account
  form.phone = account.phone
  form.code = ''
  mockCode.value = ''
}

async function sendCode() {
  if (!/^1\d{10}$/.test(form.phone)) {
    ElMessage.warning('请输入 11 位手机号')
    return
  }
  sending.value = true
  try {
    const data = await auth.sendCode(form.phone)
    startCountdown()
    if (data?.code) {
      mockCode.value = data.code
      form.code = data.code
      ElMessage.success('演示验证码已回显')
    } else {
      ElMessage.success('验证码已发送，请查收短信')
    }
  } catch (e) {
    // 错误提示由请求拦截器统一处理
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (!/^1\d{10}$/.test(form.phone)) {
    ElMessage.warning('请输入 11 位手机号')
    return
  }
  if (!/^\d{6}$/.test(form.code)) {
    ElMessage.warning('请输入 6 位验证码')
    return
  }
  try {
    const data = await auth.login(form.phone, form.code)
    ElMessage.success(`欢迎，${data.user?.nickname || '摊友'}`)
    const redirect = route.query.redirect
    if (redirect) {
      router.replace(String(redirect))
      return
    }
    if (selected.value.key === 'ops' && [1, 2].includes(Number(data.user.userType))) {
      router.replace('/ops/dashboard')
    } else {
      router.replace(auth.homePath)
    }
  } catch (e) {
    // 拦截器提示
  }
}
</script>