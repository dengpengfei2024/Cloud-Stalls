<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">经营看板</div>
        <div class="page-head-desc">星港夜市 · 收入、订单、出摊率、客流与热榜聚合。数据来自交易、摊位、营销三个服务。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
        <button class="swiss-btn" type="button" @click="router.push('/admin/finance')">资金与退款</button>
        <button class="swiss-btn primary" type="button" @click="reindex">重建商品索引</button>
      </div>
    </div>

    <div class="stat-grid">
      <StatCard label="今日营收" :value="`¥${money(overview.revenue)}`" :foot="`${overview.paidOrderCount || 0} 笔已支付`" />
      <StatCard label="今日订单" :value="overview.orderCount ?? '—'" :foot="`取消 ${overview.canceledOrderCount || 0} 笔`" />
      <StatCard label="出摊率" :value="`${overview.attendanceRate ?? 0}%`" :foot="`${overview.openStallCount || 0}/${overview.stallCount || 0} 个摊位`" />
      <StatCard label="资金净额" :value="`¥${money(finance.net)}`" :foot="`退款 ¥${money(finance.refund)}`" />
    </div>

    <div class="grid-2 mt-24" style="align-items: start">
      <section class="panel">
        <div class="panel-title">
          <span>营收与客流趋势</span>
          <span class="tiny muted mono">LAST 14 DAYS</span>
        </div>
        <TrendChart :labels="trafficLabels" :values="trafficValues" height="250px" />
        <div class="row gap-24" style="margin-top: 12px">
          <div><div class="stat-label">累计营收</div><div class="mono strong">¥{{ money(trafficTotal) }}</div></div>
          <div><div class="stat-label">累计订单</div><div class="mono strong">{{ trafficOrders }}</div></div>
          <div><div class="stat-label">累计客流</div><div class="mono strong">{{ trafficUv }}</div></div>
        </div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>热榜摊位</span>
          <span class="tiny muted">按支付销量</span>
        </div>
        <div v-if="rank.length" class="rank-list">
          <div v-for="(item, index) in rank" :key="item.stallId" class="rank-row">
            <span class="rank-index mono">{{ String(index + 1).padStart(2, '0') }}</span>
            <span class="grow ellipsis">{{ item.stallName || `摊位 #${item.stallId}` }}</span>
            <span class="mono small">{{ item.score }}</span>
          </div>
        </div>
        <div v-else class="console-note">今天还没有支付订单，热榜会在支付成功后生成。</div>
        <div class="kpi-rule" style="margin-top: 18px"></div>
        <div class="row-between">
          <span class="console-note">搜索索引</span>
          <span class="mono small">{{ searchStatus?.docCount ?? '—' }} docs · {{ searchStatus?.enabled ? 'ES 已启用' : 'ES 关闭' }}</span>
        </div>
      </section>
    </div>

    <div class="grid-3 mt-24">
      <section class="panel">
        <div class="panel-kicker">QUICK OPS</div>
        <div class="quick-ops">
          <button type="button" @click="router.push('/admin/audits')"><span>待审核入驻</span><span>→</span></button>
          <button type="button" @click="router.push('/admin/posts')"><span>待审核笔记</span><span>→</span></button>
          <button type="button" @click="router.push('/admin/stalls')"><span>摊位状态</span><span>→</span></button>
          <button type="button" @click="router.push('/ops/dashboard')"><span>运维总览</span><span>→</span></button>
        </div>
      </section>
      <section class="panel">
        <div class="panel-kicker">TODAY</div>
        <div class="stat-value" style="font-size: 34px">{{ overview.date || today }}</div>
        <div class="console-note" style="margin-top: 8px">数据每 5 分钟由交易服务聚合一次；资金流水实时。</div>
      </section>
      <section class="panel">
        <div class="panel-kicker">SYSTEM</div>
        <div class="row-between" style="padding: 6px 0"><span class="console-note">搜索</span><span class="mono small">Elasticsearch 7.12</span></div>
        <div class="row-between" style="padding: 6px 0"><span class="console-note">分布式事务</span><span class="mono small">Seata 2.0 · {{ txStatus.seataEnabled ? '已开启' : '未开启' }}</span></div>
        <div class="row-between" style="padding: 6px 0"><span class="console-note">缓存</span><span class="mono small">Redis + Caffeine</span></div>
        <div class="row-between" style="padding: 6px 0"><span class="console-note">消息</span><span class="mono small">RabbitMQ</span></div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import StatCard from '../../components/StatCard.vue'
import TrendChart from '../../components/TrendChart.vue'
import { adminApi, opsApi, refundApi } from '../../api'
import { money } from '../../api/http'

const router = useRouter()
const today = new Date().toISOString().slice(0, 10)
const overview = reactive({})
const finance = reactive({ income: 0, refund: 0, net: 0 })
const traffic = ref([])
const rank = ref([])
const searchStatus = ref(null)
const txStatus = reactive({ seataEnabled: false, seataServer: '—' })

const trafficLabels = computed(() => traffic.value.map((p) => String(p.date).slice(5)))
const trafficValues = computed(() => traffic.value.map((p) => Number(p.amount || 0)))
const trafficTotal = computed(() => traffic.value.reduce((s, p) => s + Number(p.amount || 0), 0))
const trafficOrders = computed(() => traffic.value.reduce((s, p) => s + Number(p.orderCount || 0), 0))
const trafficUv = computed(() => traffic.value.reduce((s, p) => s + Number(p.uv || 0), 0))

async function load() {
  const [overviewRes, trafficRes, rankRes, financeRes, searchRes, txRes] = await Promise.allSettled([
    adminApi.dashboard({ marketId: 1, date: today }),
    adminApi.traffic({ marketId: 1, days: 14 }),
    adminApi.stallRank({ limit: 5 }),
    refundApi.adminSummary(),
    adminApi.searchStatus(),
    refundApi.txStatus()
  ])
  if (overviewRes.status === 'fulfilled') Object.assign(overview, overviewRes.value.data || {})
  if (trafficRes.status === 'fulfilled') traffic.value = trafficRes.value.data || []
  if (rankRes.status === 'fulfilled') rank.value = rankRes.value.data || []
  if (financeRes.status === 'fulfilled') Object.assign(finance, financeRes.value.data || {})
  if (searchRes.status === 'fulfilled') searchStatus.value = searchRes.value.data
  if (txRes.status === 'fulfilled') Object.assign(txStatus, txRes.value.data || {})
}

async function reindex() {
  const res = await adminApi.reindex()
  ElMessage.success(`索引重建完成：${res.data?.count ?? 0} 条`)
  await load()
}

onMounted(load)
</script>

<style scoped>
.rank-list { display: flex; flex-direction: column; }
.rank-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #e7e1d6;
  min-width: 0;
}
.rank-row:last-child { border-bottom: 0; }
.rank-index { color: #8b8377; font-size: 11px; width: 22px; flex: 0 0 auto; }
.quick-ops { display: flex; flex-direction: column; }
.quick-ops button {
  border: 0;
  border-bottom: 1px solid #e7e1d6;
  background: transparent;
  padding: 12px 0;
  display: flex;
  justify-content: space-between;
  cursor: pointer;
  font-size: 12px;
  color: #2c2823;
}
.quick-ops button:hover { color: #7c1f2d; }
.quick-ops button:last-child { border-bottom: 0; }
.mt-24 { margin-top: 24px; }
</style>