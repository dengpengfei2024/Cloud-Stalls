<template>
  <div class="c-container c-page">
    <div class="row-between wrap" style="align-items: flex-end">
      <div>
        <div class="c-page-title">我的订单</div>
        <p class="muted" style="margin-top: 6px">下单、支付、取餐和退款都在这里。</p>
      </div>
      <router-link to="/home" class="c-link">继续逛 →</router-link>
    </div>

    <div class="c-toolbar">
      <button
        v-for="item in tabs"
        :key="item.value"
        class="chip"
        :class="{ active: status === item.value }"
        type="button"
        @click="changeStatus(item.value)"
      >{{ item.label }}</button>
    </div>

    <div v-if="loading">
      <el-skeleton animated :rows="6" />
    </div>
    <div v-else-if="orders.length" class="order-list">
      <article v-for="order in orders" :key="order.orderNo" class="order-card">
        <div class="order-head">
          <div class="row gap-8 wrap" style="min-width: 0">
            <span class="tiny muted mono">{{ order.orderNo }}</span>
            <OrderStatusTag :status="order.status" :label="order.statusText" />
          </div>
          <span class="tiny muted">{{ shortTime(order.createTime) }}</span>
        </div>
        <div class="order-main">
          <div class="order-thumbs">
            <div v-for="item in order.items?.slice(0, 3)" :key="item.productId" class="order-thumb">
              {{ item.productName?.slice(0, 1) || '摊' }}
            </div>
          </div>
          <div class="grow">
            <div class="strong ellipsis">{{ order.stallName || `摊位 #${order.stallId}` }}</div>
            <div class="tiny muted ellipsis" style="margin-top: 4px">
              {{ order.items?.map((i) => `${i.productName}×${i.quantity}`).join('、') }}
            </div>
            <div v-if="order.pickupNoText" class="tiny" style="margin-top: 6px; color: var(--wine)">
              取餐号 {{ order.pickupNoText }}
            </div>
          </div>
          <div class="order-amount">
            <div class="price">{{ money(order.payAmount) }}</div>
            <div class="tiny muted">已优惠 ¥{{ money(order.discountAmount) }}</div>
          </div>
        </div>
        <div class="order-actions">
          <button class="c-btn c-btn-outline c-btn-sm" type="button" @click="router.push(`/orders/${order.orderNo}`)">订单详情</button>
          <button v-if="order.status === 0" class="c-btn c-btn-primary c-btn-sm" type="button" @click="pay(order)">去支付</button>
          <button v-if="order.status === 0" class="c-btn c-btn-outline c-btn-sm" type="button" @click="cancel(order)">取消</button>
          <button v-if="[1, 2, 3, 4].includes(Number(order.status))" class="c-btn c-btn-outline c-btn-sm" type="button" @click="applyRefund(order)">申请退款</button>
        </div>
      </article>
    </div>
    <EmptyBlock v-else title="还没有订单" desc="去市集里挑一家摊位，下一单试试。" />

    <div v-if="total > size" class="center" style="margin-top: 26px">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="changePage" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import OrderStatusTag from '../../components/OrderStatusTag.vue'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { orderApi } from '../../api'
import { money, shortTime } from '../../api/http'

const router = useRouter()
const loading = ref(true)
const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const status = ref(null)
const tabs = [
  { label: '全部', value: null },
  { label: '待支付', value: 0 },
  { label: '进行中', value: 1 },
  { label: '已完成', value: 5 },
  { label: '退款', value: 8 }
]

async function load() {
  loading.value = true
  try {
    const res = await orderApi.page({ page: page.value, size, status: status.value ?? undefined })
    orders.value = res.data?.list || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function changeStatus(value) {
  status.value = value
  page.value = 1
  load()
}

function changePage(value) {
  page.value = value
  load()
}

async function pay(order) {
  try {
    await orderApi.pay(order.orderNo)
    await orderApi.mockSuccess(order.orderNo)
    ElMessage.success('模拟支付成功')
    await load()
  } catch (e) {
    // 拦截器提示
  }
}

async function cancel(order) {
  const { value } = await ElMessageBox.prompt('取消原因（可留空）', '取消订单', {
    inputPlaceholder: '比如：临时有事',
    confirmButtonText: '确认取消',
    cancelButtonText: '再想想'
  })
  await orderApi.cancel(order.orderNo, value || '用户取消')
  ElMessage.success('订单已取消')
  await load()
}

async function applyRefund(order) {
  const { value } = await ElMessageBox.prompt('退款原因', '申请退款', {
    inputPlaceholder: '请填写退款原因',
    confirmButtonText: '提交申请',
    cancelButtonText: '取消'
  })
  if (!value) {
    ElMessage.warning('请填写退款原因')
    return
  }
  await orderApi.refund(order.orderNo, value)
  ElMessage.success('退款申请已提交，等待摊主/平台审核')
  await load()
}

onMounted(load)
</script>

<style scoped>
.order-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.order-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-c);
  padding: 16px 18px;
  box-shadow: var(--shadow-soft);
}
.order-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--line);
}
.order-main {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 0;
  min-width: 0;
}
.order-thumbs {
  display: flex;
  flex: 0 0 auto;
}
.order-thumb {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  background: linear-gradient(135deg, #efe4d4, #dfcfba);
  color: rgba(94, 22, 33, 0.58);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  margin-left: -8px;
  border: 2px solid var(--surface);
}
.order-thumb:first-child { margin-left: 0; }
.order-amount {
  flex: 0 0 auto;
  text-align: right;
}
.order-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
  border-top: 1px dashed var(--line);
  padding-top: 12px;
}
@media (max-width: 640px) {
  .order-main { align-items: flex-start; flex-wrap: wrap; }
  .order-amount { width: 100%; text-align: left; }
  .order-actions { justify-content: flex-start; }
}
</style>