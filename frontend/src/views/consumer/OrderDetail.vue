<template>
  <div class="c-container c-page">
    <div class="row-between wrap" style="align-items: flex-end">
      <div>
        <div class="c-page-title">订单详情</div>
        <p class="muted mono small" style="margin-top: 6px">{{ orderNo }}</p>
      </div>
      <button class="c-btn c-btn-outline c-btn-sm" type="button" @click="router.push('/orders')">返回订单列表</button>
    </div>

    <div v-if="loading" class="c-card" style="margin-top: 22px">
      <el-skeleton animated :rows="6" />
    </div>
    <template v-else-if="order">
      <section class="status-banner" :class="`banner-${order.status}`">
        <div>
          <div class="status-kicker">ORDER STATUS</div>
          <div class="status-title">{{ order.statusText }}</div>
          <p class="status-desc">{{ statusDesc }}</p>
        </div>
        <div v-if="order.pickupNoText" class="pickup-box">
          <div class="tiny">取餐号</div>
          <strong>{{ order.pickupNoText }}</strong>
        </div>
        <div v-else class="pickup-box faint">
          <div class="tiny">取餐号</div>
          <strong>待生成</strong>
        </div>
      </section>

      <div class="detail-grid">
        <div class="detail-main">
          <section class="c-card">
            <div class="panel-kicker">ITEMS</div>
            <div v-for="item in order.items || []" :key="item.productId" class="detail-item">
              <div class="detail-thumb">{{ item.productName?.slice(0, 1) }}</div>
              <div class="grow">
                <div class="strong">{{ item.productName }}</div>
                <div class="tiny muted">¥{{ money(item.price) }} × {{ item.quantity }}</div>
              </div>
              <div class="price">{{ money(item.amount) }}</div>
            </div>
            <div class="detail-amounts">
              <div class="row-between tiny muted"><span>商品小计</span><span>¥{{ money(order.totalAmount) }}</span></div>
              <div class="row-between tiny muted" style="margin-top: 6px"><span>优惠</span><span>-¥{{ money(order.discountAmount) }}</span></div>
              <div class="row-between" style="margin-top: 10px"><span class="strong">实付</span><span class="price" style="font-size: 22px">{{ money(order.payAmount) }}</span></div>
            </div>
          </section>

          <section class="c-card" style="margin-top: 14px">
            <div class="panel-kicker">PROGRESS</div>
            <div class="progress">
              <div v-for="(step, index) in steps" :key="step.label" class="progress-step" :class="{ done: step.done, active: step.active }">
                <div class="progress-dot">{{ step.done ? '✓' : index + 1 }}</div>
                <div class="progress-text">
                  <div class="strong small">{{ step.label }}</div>
                  <div class="tiny muted">{{ step.time || '—' }}</div>
                </div>
              </div>
            </div>
          </section>
        </div>

        <aside class="detail-side">
          <section class="c-card">
            <div class="panel-kicker">ORDER INFO</div>
            <div class="kv"><span>摊位</span><strong>{{ order.stallName || `#${order.stallId}` }}</strong></div>
            <div class="kv"><span>下单时间</span><strong>{{ shortTime(order.createTime) }}</strong></div>
            <div class="kv"><span>支付方式</span><strong>{{ order.payChannel || '—' }}</strong></div>
            <div class="kv"><span>支付时间</span><strong>{{ shortTime(order.payTime) }}</strong></div>
            <div class="kv" v-if="order.remark"><span>备注</span><strong>{{ order.remark }}</strong></div>
            <div class="kv" v-if="refund"><span>退款状态</span><strong>{{ refund.statusText }}</strong></div>
          </section>

          <section class="c-card" style="margin-top: 14px">
            <div class="panel-kicker">ACTIONS</div>
            <div class="action-stack">
              <button v-if="order.status === 0" class="c-btn c-btn-primary full" type="button" @click="pay">模拟支付</button>
              <button v-if="order.status === 0" class="c-btn c-btn-outline full" type="button" @click="cancel">取消订单</button>
              <button v-if="[1, 2, 3, 4].includes(Number(order.status))" class="c-btn c-btn-outline full" type="button" @click="applyRefund">申请退款</button>
              <button class="c-btn c-btn-outline full" type="button" @click="router.push(`/stalls/${order.stallId}`)">回到摊位</button>
            </div>
            <div class="console-note" style="margin-top: 12px">状态变化会通过 SSE 实时推送；断线后刷新页面也能看到最新状态。</div>
          </section>
        </aside>
      </div>
    </template>
    <EmptyBlock v-else title="订单不存在" desc="可能订单号有误，返回列表看看。" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import OrderStatusTag from '../../components/OrderStatusTag.vue'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { orderApi, refundApi } from '../../api'
import { money, shortTime, sseOrder } from '../../api/http'

const route = useRoute()
const router = useRouter()
const orderNo = computed(() => String(route.params.orderNo))
const loading = ref(true)
const order = ref(null)
const refund = ref(null)
let closeSse = null

const statusMap = {
  0: '订单已创建，等待支付。演示环境可以直接模拟支付。',
  1: '支付成功，等待摊主接单。',
  2: '摊主已接单，正在准备你的订单。',
  3: '正在制作，请稍候。',
  4: '制作完成，请凭取餐号到摊位领取。',
  5: '订单已完成，祝你吃得开心。',
  6: '订单已取消。',
  7: '退款申请已提交，等待摊主或平台审核。',
  8: '退款已完成，款项按原路退回（演示为模拟）。'
}
const statusDesc = computed(() => statusMap[order.value?.status] || '')
const steps = computed(() => {
  const status = Number(order.value?.status || 0)
  const paid = status >= 1 && status <= 5
  const accepted = status >= 2 && status <= 5
  const making = status >= 3 && status <= 5
  const ready = status >= 4 && status <= 5
  return [
    { label: '创建订单', done: true, active: status === 0, time: shortTime(order.value?.createTime) },
    { label: '支付', done: paid, active: status === 0, time: shortTime(order.value?.payTime) },
    { label: '摊主接单', done: accepted, active: status === 1, time: accepted ? '已接单' : '—' },
    { label: '制作中', done: making, active: status === 2, time: making ? '制作中' : '—' },
    { label: '待取餐', done: ready, active: status === 3, time: ready ? '已就绪' : '—' },
    { label: '完成', done: status === 5, active: status === 4, time: shortTime(order.value?.finishTime) }
  ]
})

async function load() {
  loading.value = true
  try {
    const res = await orderApi.detail(orderNo.value)
    order.value = res.data
    try {
      const refunds = await refundApi.mine({ page: 1, size: 20 })
      refund.value = (refunds.data?.list || []).find((r) => r.orderNo === orderNo.value) || null
    } catch (e) {
      refund.value = null
    }
    if ([0, 1, 2, 3, 4].includes(Number(order.value.status))) {
      closeSse?.()
      closeSse = sseOrder(orderNo.value, {
        onEvent: async (event, data) => {
          if (event === 'order-status') {
            try {
              const payload = JSON.parse(data)
              if (payload.status !== undefined) {
                await load()
              }
            } catch (e) {
              // 忽略非 JSON 事件
            }
          }
        }
      })
    }
  } finally {
    loading.value = false
  }
}

async function pay() {
  try {
    await orderApi.pay(orderNo.value)
    await orderApi.mockSuccess(orderNo.value)
    ElMessage.success('模拟支付成功')
    await load()
  } catch (e) {
    // 拦截器提示
  }
}

async function cancel() {
  const { value } = await ElMessageBox.prompt('取消原因（可留空）', '取消订单', {
    inputPlaceholder: '临时有事',
    confirmButtonText: '确认取消',
    cancelButtonText: '再想想'
  })
  await orderApi.cancel(orderNo.value, value || '用户取消')
  ElMessage.success('订单已取消')
  await load()
}

async function applyRefund() {
  const { value } = await ElMessageBox.prompt('退款原因', '申请退款', {
    inputPlaceholder: '请填写退款原因',
    confirmButtonText: '提交申请',
    cancelButtonText: '取消'
  })
  if (!value) {
    ElMessage.warning('请填写退款原因')
    return
  }
  await orderApi.refund(orderNo.value, value)
  ElMessage.success('退款申请已提交')
  await load()
}

onMounted(load)
onBeforeUnmount(() => closeSse?.())
</script>

<style scoped>
.status-banner {
  margin-top: 22px;
  border-radius: var(--radius-c);
  padding: 24px 28px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: linear-gradient(120deg, #2a1719, #5e1621 60%, #8a3542);
  color: #fff8ef;
}
.status-kicker {
  font-size: 10px;
  letter-spacing: 0.2em;
  color: #e8c9a8;
}
.status-title {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: -0.04em;
  margin-top: 6px;
}
.status-desc {
  color: rgba(255, 248, 239, 0.68);
  font-size: 12px;
  margin-top: 6px;
  max-width: 520px;
}
.pickup-box {
  flex: 0 0 auto;
  text-align: right;
  border-left: 1px solid rgba(255, 248, 239, 0.24);
  padding-left: 26px;
}
.pickup-box strong {
  display: block;
  font-family: var(--font-mono);
  font-size: 38px;
  line-height: 1;
  margin-top: 4px;
}
.pickup-box.faint { opacity: 0.5; }
.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 14px;
  margin-top: 14px;
  align-items: start;
}
.detail-main { min-width: 0; }
.detail-side { min-width: 0; }
.detail-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
  min-width: 0;
}
.detail-item:last-of-type { border-bottom: 0; }
.detail-thumb {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #efe4d4, #dfcfba);
  color: rgba(94, 22, 33, 0.58);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  flex: 0 0 auto;
}
.detail-amounts {
  border-top: 1px dashed var(--line);
  padding-top: 14px;
  margin-top: 6px;
}
.kv {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 8px 0;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
}
.kv:last-child { border-bottom: 0; }
.kv span { color: var(--muted); flex: 0 0 auto; }
.kv strong { font-weight: 600; text-align: right; min-width: 0; word-break: break-all; }
.progress {
  display: flex;
  flex-direction: column;
  gap: 0;
}
.progress-step {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  position: relative;
  padding-bottom: 18px;
  min-width: 0;
}
.progress-step:not(:last-child)::before {
  content: "";
  position: absolute;
  left: 10px;
  top: 22px;
  bottom: 0;
  width: 1px;
  background: var(--line);
}
.progress-dot {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 1px solid var(--line-strong);
  background: var(--surface);
  color: var(--muted);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  flex: 0 0 auto;
  z-index: 1;
}
.progress-step.done .progress-dot {
  background: var(--wine);
  border-color: var(--wine);
  color: #fff;
}
.progress-step.active .progress-dot {
  border-color: var(--wine);
  color: var(--wine);
}
.action-stack {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
@media (max-width: 900px) {
  .detail-grid { grid-template-columns: 1fr; }
  .status-banner { flex-direction: column; align-items: flex-start; }
  .pickup-box { border-left: 0; padding-left: 0; text-align: left; }
}
</style>