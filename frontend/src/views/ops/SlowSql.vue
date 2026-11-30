<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">慢 SQL 诊断</div>
        <div class="page-head-desc">规则匹配扫描行数、SELECT *、深分页、执行时长，给出索引与改写建议，不自动执行。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <div class="filter-bar">
      <select v-model.number="minMs" class="swiss-input" style="width: 160px" @change="loadSql">
        <option :value="0">全部耗时</option>
        <option :value="500">≥ 500ms</option>
        <option :value="1000">≥ 1s</option>
        <option :value="2000">≥ 2s</option>
      </select>
      <div class="spacer"></div>
      <span class="console-note">{{ total }} 条慢 SQL</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>SQL</th><th>耗时</th><th>扫描/返回</th><th>诊断结果</th><th>建议</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="sql in list" :key="sql.id">
            <td style="max-width: 380px">
              <div class="mono small ellipsis">{{ sql.sqlText }}</div>
              <div class="row-sub mono">{{ sql.dbName || 'cloud_stalls' }} · {{ shortTime(sql.createTime) }}</div>
            </td>
            <td class="mono" :style="{ color: sql.executeTime >= 2000 ? '#a83232' : '#2c2823' }">{{ sql.executeTime }} ms</td>
            <td class="mono">{{ sql.rowsExamined || 0 }} / {{ sql.rowsSent || 0 }}</td>
            <td style="max-width: 260px"><div class="clamp-2 small">{{ sql.analyzeResult || '未分析' }}</div></td>
            <td style="max-width: 260px"><div class="clamp-2 small muted">{{ sql.suggestion || '—' }}</div></td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <button class="swiss-btn primary" type="button" @click="analyze(sql)">诊断</button>
              </div>
            </td>
          </tr>
          <tr v-if="!list.length"><td colspan="6" class="muted">暂无慢 SQL 记录。可以在数据库里插入一条演示数据。</td></tr>
        </tbody>
      </table>
    </div>

    <section class="panel mt-24">
      <div class="panel-title">
        <span>告警</span>
        <span class="tiny muted">慢 SQL 分析超过 2s 自动生成</span>
      </div>
      <div v-for="alert in alerts" :key="alert.id" class="alert-row">
        <span class="order-status" :class="alert.level >= 3 ? 'status-8' : 'status-0'">L{{ alert.level }}</span>
        <div class="grow" style="min-width: 0">
          <div class="small ellipsis">{{ alert.content }}</div>
          <div class="row-sub">{{ alert.alertType }} · {{ shortTime(alert.createTime) }}</div>
        </div>
        <button v-if="alert.status === 0" class="swiss-btn" type="button" @click="ack(alert)">认领</button>
        <span v-else class="console-note">已认领</span>
      </div>
      <div v-if="!alerts.length" class="console-note">暂无告警。</div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { opsApi } from '../../api'
import { shortTime } from '../../api/http'

const list = ref([])
const total = ref(0)
const minMs = ref(0)
const alerts = ref([])

async function loadSql() {
  const res = await opsApi.slowSql({ page: 1, size: 100, minMs: minMs.value || undefined })
  list.value = res.data?.list || []
  total.value = res.data?.total || 0
}

async function loadAlerts() {
  const res = await opsApi.alerts({ page: 1, size: 20 })
  alerts.value = res.data?.list || []
}

async function load() {
  await Promise.allSettled([loadSql(), loadAlerts()])
}

async function analyze(sql) {
  const res = await opsApi.analyzeSql(sql.id)
  ElMessage.success('诊断完成')
  const index = list.value.findIndex((item) => item.id === sql.id)
  if (index >= 0) list.value[index] = res.data
  await loadAlerts()
}

async function ack(alert) {
  await opsApi.ackAlert(alert.id)
  ElMessage.success('已认领')
  await loadAlerts()
}

onMounted(load)
</script>

<style scoped>
.alert-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 0;
  border-bottom: 1px solid #e7e1d6;
  min-width: 0;
}
.alert-row:last-child { border-bottom: 0; }
.mt-24 { margin-top: 24px; }
</style>