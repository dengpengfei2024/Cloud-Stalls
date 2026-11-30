<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">订单工作台</div>
        <div class="page-head-desc">接单 → 制作 → 待取餐 → 完成。拒单会自动进入退款流程。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <div class="filter-bar">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        class="swiss-btn"
        :class="{ primary: status === tab.value }"
        type="button"
        @click="changeStatus(tab.value)"
      >{{ tab.label }}</button>
      <div class="spacer"></div>
      <span class="console-note">共 {{ total }} 笔</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>订单 / 时间</th>
            <th>商品</th>
            <th>金额</th>
            <th>状态</th>
            <th>取餐号</th>
            <th class="right">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="order in orders" :key="order.orderNo">
            <td>
              <div class="row-title mono">{{ order.orderNo }}</div>
              <div class="row-sub">{{ shortTime(order.createTime) }}</div>
            </td>
            <td style="max-width: 280px">
              <div class="ellipsis">{{ order.items?.map((i) => `${i.productName}×${i.quantity}`).join('、') }}</div>
              <div v-if="order.remark" class="row-sub ellipsis">备注：{{ order.remark }}</div>
            </td>
            <td class="mono">¥{{ money(order.payAmount) }}</td>
            <td><span class="order-status" :class="`status-${order.status}`">{{ order.statusText }}</span></td>
            <td class="mono">{{ order.pickupNoText || '—' }}</td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <button v-if="order.status === 1" class="swiss-btn primary" type="button" @click="action(order, 'accept')">接单</button>
                <button v-if="order.status === 2" class="swiss-btn" type="button" @click="action(order, 'start')">开始制作</button>
                <button v-if="[2, 3].includes(Number(order.status))" class="swiss-btn primary" type="button" @click="action(order, 'ready')">制作完成</button>
                <button v-if="order.status === 4" class="swiss-btn primary" type="button" @click="action(order, 'complete')">完成取餐</button>
                <button v-if="[1, 2, 3].includes(Number(order.status))" class="swiss-btn danger" type="button" @click="reject(order)">拒单</button>
                <button class="swiss-btn ghost" type="button" @click="detail(order)">详情</button>
              </div>
            </td>
          </tr>
          <tr v-if="!orders.length">
            <td colspan="6" class="muted">暂无工单，等消费者下单后会自动出现在这里。</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="row-between" style="margin-top: 16px">
      <span class="console-note">订单状态会同步到消费者端 SSE。</span>
      <el-pagination
        small
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="size"
        :current-page="page"
        @current-change="changePage"
      />
    </div>

    <el-dialog v-model="detailVisible" title="订单详情" width="560px">
      <template v-if="current">
        <div class="row-between" style="padding-bottom: 12px; border-bottom: 1px solid #ddd6c8">
          <div>
            <div class="mono strong">{{ current.orderNo }}</div>
            <div class="row-sub">{{ shortTime(current.createTime) }}</div>
          </div>
          <span class="order-status" :class="`status-${current.status}`">{{ current.statusText }}</span>
        </div>
        <div v-for="item in current.items" :key="item.productId" class="row-between" style="padding: 10px 0; border-bottom: 1px solid #eee8dc">
          <span>{{ item.productName }} × {{ item.quantity }}</span>
          <span class="mono">¥{{ money(item.amount) }}</span>
        </div>
        <div class="row-between" style="padding-top: 14px">
          <span class="muted">实付</span>
          <strong class="mono">¥{{ money(current.payAmount) }}</strong>
        </div>
        <div class="row-between" style="padding-top: 8px">
          <span class="muted">取餐号</span>
          <strong class="mono">{{ current.pickupNoText || '—' }}</strong>
        </div>
        <div v-if="current.remark" class="console-note" style="margin-top: 12px">备注：{{ current.remark }}</div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { merchantApi } from '../../api'
import { money, shortTime } from '../../api/http'

const tabs = [
  { label: '全部', value: null },
  { label: '待接单', value: 1 },
  { label: '制作中', value: 3 },
  { label: '待取餐', value: 4 },
  { label: '已完成', value: 5 }
]
const status = ref(null)
const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const detailVisible = ref(false)
const current = ref(null)

async function load() {
  const res = await merchantApi.orders({ page: page.value, size, status: status.value ?? undefined })
  orders.value = res.data?.list || []
  total.value = res.data?.total || 0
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

async function action(order, actionName) {
  const labels = { accept: '接单', start: '开始制作', ready: '制作完成', complete: '完成取餐' }
  try {
    await merchantApi.orderAction(order.orderNo, actionName)
    ElMessage.success(`${labels[actionName]}成功`)
    await load()
  } catch (e) {
    // 拦截器提示
  }
}

async function reject(order) {
  const { value } = await ElMessageBox.prompt('拒单原因', '拒单并退款', {
    inputPlaceholder: '比如：食材售罄',
    confirmButtonText: '确认拒单',
    cancelButtonText: '取消'
  })
  try {
    await merchantApi.rejectOrder(order.orderNo, value || '摊主拒单')
    ElMessage.success('已拒单，退款流水已生成')
    await load()
  } catch (e) {
    // 拦截器提示
  }
}

function detail(order) {
  current.value = order
  detailVisible.value = true
}

onMounted(load)
</script>