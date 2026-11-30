<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">运行总览</div>
        <div class="page-head-desc">AIDBA 演示：JVM / MySQL 指标、慢 SQL 诊断、告警与巡检报告。当前为规则引擎，RAG 接入口已预留。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
        <button class="swiss-btn" type="button" @click="router.push('/ops/slow-sql')">慢 SQL</button>
        <button class="swiss-btn primary" type="button" @click="router.push('/ops/knowledge')">知识库</button>
      </div>
    </div>

    <div class="stat-grid">
      <StatCard label="JVM 堆内存" :value="`${metric('jvm.heap.used.mb')} MB`" foot="每分钟采集" />
      <StatCard label="MySQL 连接" :value="metric('db.threads.connected')" foot="Threads_connected" />
      <StatCard label="慢查询累计" :value="metric('db.slow.queries')" foot="Slow_queries" />
      <StatCard label="待处理告警" :value="report.pendingAlerts ?? 0" foot="需要人工认领" />
    </div>

    <div class="grid-2 mt-24" style="align-items: start">
      <section class="panel">
        <div class="panel-title">
          <span>关键指标趋势</span>
          <span class="tiny muted mono">JVM HEAP · 60 MIN</span>
        </div>
        <TrendChart :labels="heapLabels" :values="heapValues" height="240px" />
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>巡检建议</span>
          <span class="tiny muted">REPORT</span>
        </div>
        <div v-for="(action, index) in report.actions || []" :key="index" class="action-row">
          <span class="mono tiny">{{ String(index + 1).padStart(2, '0') }}</span>
          <span>{{ action }}</span>
        </div>
        <div class="kpi-rule" style="margin-top: 16px"></div>
        <div class="console-note">{{ report.disclaimer || '本报告只提供诊断与建议，处置需人工确认。' }}</div>
      </section>
    </div>

    <div class="grid-2 mt-24" style="align-items: start">
      <section class="panel">
        <div class="panel-title">
          <span>最新告警</span>
          <button class="swiss-btn ghost" type="button" @click="router.push('/ops/slow-sql')">处理 →</button>
        </div>
        <div v-for="alert in alerts" :key="alert.id" class="alert-row">
          <span class="order-status" :class="alert.level >= 3 ? 'status-8' : 'status-0'">
            L{{ alert.level }}
          </span>
          <div class="grow" style="min-width: 0">
            <div class="small ellipsis">{{ alert.content }}</div>
            <div class="row-sub">{{ alert.alertType }} · {{ shortTime(alert.createTime) }}</div>
          </div>
          <span class="console-note">{{ alert.status === 0 ? '待处理' : '已认领' }}</span>
        </div>
        <div v-if="!alerts.length" class="console-note">暂无告警。</div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>慢 SQL Top</span>
          <span class="tiny muted">按耗时</span>
        </div>
        <div v-for="sql in slowTop" :key="sql.id" class="sql-row">
          <div class="row-between">
            <span class="mono small">#{{ sql.id }}</span>
            <span class="mono small" style="color: #a83232">{{ sql.executeTime }} ms</span>
          </div>
          <div class="row-sub ellipsis">{{ sql.sqlText }}</div>
        </div>
        <div v-if="!slowTop.length" class="console-note">暂无慢 SQL 记录。</div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import StatCard from '../../components/StatCard.vue'
import TrendChart from '../../components/TrendChart.vue'
import { opsApi } from '../../api'
import { shortTime } from '../../api/http'

const router = useRouter()
const metrics = ref([])
const report = ref({})
const alerts = ref([])
const slowTop = ref([])

function metric(name) {
  const item = metrics.value.find((m) => m.metricName === name)
  if (!item) return '—'
  const value = Number(item.metricValue)
  return Number.isFinite(value) ? value.toFixed(value > 100 ? 0 : 1) : item.metricValue
}

const heap = computed(() =>
  metrics.value
    .filter((m) => m.metricName === 'jvm.heap.used.mb')
    .sort((a, b) => String(a.collectTime).localeCompare(String(b.collectTime)))
)
const heapLabels = computed(() => heap.value.map((m) => String(m.collectTime).slice(11, 16)))
const heapValues = computed(() => heap.value.map((m) => Number(m.metricValue)))

async function load() {
  const [metricRes, reportRes, alertRes, slowRes] = await Promise.allSettled([
    opsApi.metrics({ minutes: 60 }),
    opsApi.reports(),
    opsApi.alerts({ page: 1, size: 5, status: 0 }),
    opsApi.slowSql({ page: 1, size: 5, minMs: 200 })
  ])
  if (metricRes.status === 'fulfilled') metrics.value = metricRes.value.data || []
  if (reportRes.status === 'fulfilled') report.value = reportRes.value.data || {}
  if (alertRes.status === 'fulfilled') alerts.value = alertRes.value.data?.list || []
  if (slowRes.status === 'fulfilled') slowTop.value = slowRes.value.data?.list || []
}

onMounted(load)
</script>

<style scoped>
.action-row {
  display: flex;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid #e7e1d6;
  font-size: 12px;
  align-items: flex-start;
}
.action-row:last-child { border-bottom: 0; }
.action-row .mono { color: #8b8377; flex: 0 0 auto; }
.alert-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 0;
  border-bottom: 1px solid #e7e1d6;
  min-width: 0;
}
.alert-row:last-child { border-bottom: 0; }
.sql-row {
  padding: 10px 0;
  border-bottom: 1px solid #e7e1d6;
  min-width: 0;
}
.sql-row:last-child { border-bottom: 0; }
.sql-row .row-sub {
  font-family: var(--font-mono);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mt-24 { margin-top: 24px; }
</style>