<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">指标采集</div>
        <div class="page-head-desc">JVM 堆内存 / 线程数 + MySQL 全局状态，每分钟写入 t_ops_metric。演示趋势与快照。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <div class="filter-bar">
      <select v-model="name" class="swiss-input" style="width: 220px" @change="load">
        <option value="">全部指标</option>
        <option v-for="item in names" :key="item" :value="item">{{ item }}</option>
      </select>
      <select v-model.number="minutes" class="swiss-input" style="width: 130px" @change="load">
        <option :value="15">最近 15 分钟</option>
        <option :value="60">最近 60 分钟</option>
        <option :value="240">最近 4 小时</option>
        <option :value="1440">最近 24 小时</option>
      </select>
      <div class="spacer"></div>
      <span class="console-note">{{ metrics.length }} 条采样</span>
    </div>

    <div class="grid-2" style="align-items: start">
      <section class="panel">
        <div class="panel-title">
          <span>{{ name || 'jvm.heap.used.mb' }}</span>
          <span class="tiny muted mono">TIME SERIES</span>
        </div>
        <TrendChart :labels="labels" :values="values" height="260px" />
      </section>
      <section class="panel">
        <div class="panel-title">最新快照</div>
        <div class="snapshot">
          <div v-for="item in latest" :key="item.name" class="snapshot-row">
            <span class="console-note">{{ item.name }}</span>
            <span class="mono strong">{{ item.value }}</span>
          </div>
        </div>
      </section>
    </div>

    <div class="table-wrap mt-24">
      <table class="data-table">
        <thead><tr><th>指标</th><th>值</th><th>标签</th><th>采集时间</th></tr></thead>
        <tbody>
          <tr v-for="item in metrics.slice(0, 200)" :key="item.id">
            <td class="mono">{{ item.metricName }}</td>
            <td class="mono">{{ Number(item.metricValue).toFixed(2) }}</td>
            <td class="mono muted">{{ item.tags || '—' }}</td>
            <td class="muted">{{ shortTime(item.collectTime) }}</td>
          </tr>
          <tr v-if="!metrics.length"><td colspan="4" class="muted">暂无指标数据。</td></tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import TrendChart from '../../components/TrendChart.vue'
import { opsApi } from '../../api'
import { shortTime } from '../../api/http'

const name = ref('jvm.heap.used.mb')
const minutes = ref(60)
const metrics = ref([])
const names = [
  'jvm.heap.used.mb',
  'jvm.threads.live',
  'db.threads.connected',
  'db.slow.queries',
  'db.innodb.row.lock.waits',
  'db.questions'
]

const series = computed(() =>
  metrics.value
    .filter((m) => m.metricName === (name.value || 'jvm.heap.used.mb'))
    .sort((a, b) => String(a.collectTime).localeCompare(String(b.collectTime)))
)
const labels = computed(() => series.value.map((m) => String(m.collectTime).slice(11, 16)))
const values = computed(() => series.value.map((m) => Number(m.metricValue)))
const latest = computed(() => {
  const map = new Map()
  for (const item of metrics.value) {
    if (!map.has(item.metricName)) map.set(item.metricName, item)
  }
  return Array.from(map.values()).map((item) => ({
    name: item.metricName,
    value: Number(item.metricValue).toFixed(2)
  }))
})

async function load() {
  const res = await opsApi.metrics({ name: name.value || undefined, minutes: minutes.value })
  metrics.value = res.data || []
}

onMounted(load)
</script>

<style scoped>
.snapshot-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid #e7e1d6;
}
.snapshot-row:last-child { border-bottom: 0; }
.mt-24 { margin-top: 24px; }
</style>