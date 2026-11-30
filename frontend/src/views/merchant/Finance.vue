<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">资金与退款</div>
        <div class="page-head-desc">支付入账、退款出账都写资金流水；退款需要摊主或平台审核。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <div class="stat-grid">
      <StatCard label="累计入账" :value="`¥${money(summary.income)}`" foot="支付成功流水" />
      <StatCard label="累计退款" :value="`¥${money(summary.refund)}`" foot="退款成功流水" />
      <StatCard label="资金净额" :value="`¥${money(summary.net)}`" foot="入账 - 退款" />
      <StatCard label="待审核退款" :value="pendingRefunds" foot="需要摊主处理" />
    </div>

    <div class="filter-bar mt-24">
      <button class="swiss-btn" :class="{ primary: tab === 'refunds' }" type="button" @click="tab = 'refunds'">退款审核</button>
      <button class="swiss-btn" :class="{ primary: tab === 'flows' }" type="button" @click="tab = 'flows'">资金流水</button>
      <div class="spacer"></div>
      <select v-model="statusFilter" class="swiss-input" style="width: 130px" @change="loadRefunds">
        <option :value="null">全部退款单</option>
        <option :value="0">待审核</option>
        <option :value="2">已退款</option>
        <option :value="3">已驳回</option>
      </select>
    </div>

    <div v-if="tab === 'refunds'" class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>退款单 / 订单</th><th>金额</th><th>原因</th><th>状态</th><th>申请时间</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="refund in refunds" :key="refund.id">
            <td>
              <div class="row-title mono">{{ refund.refundNo }}</div>
              <div class="row-sub mono">{{ refund.orderNo }}</div>
            </td>
            <td class="mono">¥{{ money(refund.amount) }}</td>
            <td style="max-width: 220px"><div class="ellipsis">{{ refund.reason || '—' }}</div></td>
            <td>
              <span class="order-status" :class="`status-${refund.status}`">{{ refund.statusText }}</span>
            </td>
            <td class="muted">{{ shortTime(refund.applyTime) }}</td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <template v-if="refund.status === 0">
                  <button class="swiss-btn primary" type="button" @click="approve(refund)">同意退款</button>
                  <button class="swiss-btn danger" type="button" @click="reject(refund)">驳回</button>
                </template>
                <span v-else class="console-note">{{ refund.auditRemark || '—' }}</span>
              </div>
            </td>
          </tr>
          <tr v-if="!refunds.length"><td colspan="6" class="muted">暂无退款单。消费者申请后会出现在这里。</td></tr>
        </tbody>
      </table>
    </div>

    <div v-else class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>流水号</th><th>订单</th><th>类型</th><th>金额</th><th>渠道</th><th>时间</th></tr>
        </thead>
        <tbody>
          <tr v-for="flow in flows" :key="flow.id">
            <td class="mono">{{ flow.flowNo }}</td>
            <td class="mono">{{ flow.orderNo }}</td>
            <td>
              <span class="order-status" :class="flow.type === 1 ? 'status-1' : 'status-7'">
                {{ flow.type === 1 ? '支付入账' : '退款出账' }}
              </span>
            </td>
            <td class="mono" :style="{ color: flow.type === 1 ? '#2f6b4f' : '#a83232' }">
              {{ flow.type === 1 ? '+' : '-' }}¥{{ money(flow.amount) }}
            </td>
            <td class="mono">{{ flow.channel }}</td>
            <td class="muted">{{ shortTime(flow.createTime) }}</td>
          </tr>
          <tr v-if="!flows.length"><td colspan="6" class="muted">暂无资金流水，完成一笔支付后会生成。</td></tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatCard from '../../components/StatCard.vue'
import { refundApi } from '../../api'
import { money, shortTime } from '../../api/http'

const tab = ref('refunds')
const summary = ref({ income: 0, refund: 0, net: 0 })
const refunds = ref([])
const flows = ref([])
const statusFilter = ref(null)
const pendingRefunds = computed(() => refunds.value.filter((r) => r.status === 0).length)

async function loadSummary() {
  const res = await refundApi.merchantSummary()
  summary.value = res.data || { income: 0, refund: 0, net: 0 }
}

async function loadRefunds() {
  const res = await refundApi.merchantPage({ page: 1, size: 100, status: statusFilter.value ?? undefined })
  refunds.value = res.data?.list || []
}

async function loadFlows() {
  const res = await refundApi.merchantFlows({ limit: 100 })
  flows.value = res.data || []
}

async function load() {
  await Promise.allSettled([loadSummary(), loadRefunds(), loadFlows()])
}

async function approve(refund) {
  const { value } = await ElMessageBox.prompt('审核备注（可留空）', '同意退款', {
    inputPlaceholder: '同意退款，模拟渠道原路退回',
    confirmButtonText: '确认退款',
    cancelButtonText: '取消'
  })
  await refundApi.merchantApprove(refund.id, value || '同意退款')
  ElMessage.success('退款完成，资金流水已生成')
  await load()
}

async function reject(refund) {
  const { value } = await ElMessageBox.prompt('驳回原因', '驳回退款', {
    inputPlaceholder: '请填写驳回原因',
    confirmButtonText: '确认驳回',
    cancelButtonText: '取消'
  })
  if (!value) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  await refundApi.merchantReject(refund.id, value)
  ElMessage.success('已驳回')
  await load()
}

onMounted(load)
</script>