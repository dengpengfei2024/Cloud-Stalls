<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">经营概览</div>
        <div class="page-head-desc">
          {{ stall?.name || '当前摊位' }} · {{ stall?.marketName || '星港夜市' }} · 今日出摊状态：
          {{ stall?.openToday ? '已出摊' : '未出摊' }}
        </div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="router.push('/merchant/orders')">订单工作台</button>
        <button class="swiss-btn primary" type="button" @click="checkIn">今日出摊打卡</button>
      </div>
    </div>

    <div class="stat-grid">
      <StatCard label="近 7 日营收" :value="`¥${money(revenue.totalAmount)}`" :foot="`${revenue.orderCount || 0} 笔有效订单`" />
      <StatCard label="资金净额" :value="`¥${money(finance.net)}`" :foot="`入账 ¥${money(finance.income)} / 退款 ¥${money(finance.refund)}`" />
      <StatCard label="待处理订单" :value="pendingCount" foot="已支付 / 已接单 / 制作中" />
      <StatCard label="当前套餐" :value="stall?.subscriptionType === 2 ? '经营版' : '展示版'" :foot="stall?.subscriptionExpire ? `到期 ${shortTime(stall.subscriptionExpire)}` : '未开通'" />
    </div>

    <div class="grid-2 mt-24" style="align-items: start">
      <section class="panel">
        <div class="panel-title">
          <span>营收趋势</span>
          <span class="tiny muted mono">LAST 7 DAYS</span>
        </div>
        <TrendChart :labels="trendLabels" :values="trendValues" height="240px" />
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>商品销量 Top 5</span>
          <span class="tiny muted">近 30 天</span>
        </div>
        <div v-if="productRank.length" class="rank-list">
          <div v-for="(item, index) in productRank.slice(0, 5)" :key="item.productId" class="rank-row">
            <span class="rank-index mono">{{ String(index + 1).padStart(2, '0') }}</span>
            <span class="grow ellipsis">{{ item.productName }}</span>
            <span class="mono small">{{ item.quantity }} 份</span>
          </div>
        </div>
        <div v-else class="console-note">还没有足够的销售数据，完成几笔订单后这里会出现排名。</div>
      </section>
    </div>

    <section class="panel mt-24">
      <div class="panel-title">
        <span>最近订单</span>
        <button class="swiss-btn ghost" type="button" @click="router.push('/merchant/orders')">查看全部 →</button>
      </div>
      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr><th>订单号</th><th>商品</th><th>金额</th><th>状态</th><th>时间</th></tr>
          </thead>
          <tbody>
            <tr v-for="order in recentOrders" :key="order.orderNo">
              <td class="mono">{{ order.orderNo }}</td>
              <td>{{ order.items?.map((i) => `${i.productName}×${i.quantity}`).join('、') }}</td>
              <td class="mono">¥{{ money(order.payAmount) }}</td>
              <td><span class="order-status" :class="`status-${order.status}`">{{ order.statusText }}</span></td>
              <td class="muted">{{ shortTime(order.createTime) }}</td>
            </tr>
            <tr v-if="!recentOrders.length"><td colspan="5" class="muted">暂无订单</td></tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import StatCard from '../../components/StatCard.vue'
import TrendChart from '../../components/TrendChart.vue'
import { merchantApi, refundApi } from '../../api'
import { money, shortTime } from '../../api/http'

const router = useRouter()
const stall = ref(null)
const revenue = reactive({ totalAmount: 0, orderCount: 0, trend: [] })
const finance = reactive({ income: 0, refund: 0, net: 0 })
const recentOrders = ref([])
const productRank = ref([])
const pendingCount = ref(0)

const trendLabels = computed(() => (revenue.trend || []).map((p) => String(p.date).slice(5)))
const trendValues = computed(() => (revenue.trend || []).map((p) => Number(p.amount || 0)))

async function load() {
  const results = await Promise.allSettled([
    merchantApi.stall(),
    merchantApi.statisticsRevenue({ days: 7 }),
    merchantApi.orders({ page: 1, size: 6 }),
    merchantApi.orders({ page: 1, size: 1, status: 1 }),
    refundApi.merchantSummary(),
    merchantApi.statisticsProducts({ days: 30 })
  ])
  if (results[0].status === 'fulfilled') stall.value = results[0].value.data
  if (results[1].status === 'fulfilled') {
    const data = results[1].value.data || {}
    revenue.totalAmount = data.totalAmount || 0
    revenue.orderCount = data.orderCount || 0
    revenue.trend = data.trend || []
  }
  if (results[2].status === 'fulfilled') recentOrders.value = results[2].value.data?.list || []
  if (results[3].status === 'fulfilled') pendingCount.value = results[3].value.data?.total || 0
  if (results[4].status === 'fulfilled') Object.assign(finance, results[4].value.data || {})
  if (results[5].status === 'fulfilled') productRank.value = results[5].value.data || []
}

async function checkIn() {
  try {
    await merchantApi.checkIn()
    ElMessage.success('打卡成功，今日已出摊')
    await load()
  } catch (e) {
    // 拦截器提示
  }
}

onMounted(load)
</script>

<style scoped>
.rank-list {
  display: flex;
  flex-direction: column;
}
.rank-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #e7e1d6;
  min-width: 0;
}
.rank-row:last-child { border-bottom: 0; }
.rank-index {
  color: #8b8377;
  font-size: 11px;
  width: 22px;
  flex: 0 0 auto;
}
.mt-24 { margin-top: 24px; }
</style>