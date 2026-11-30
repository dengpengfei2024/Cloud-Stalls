<template>
  <div class="c-container c-page">
    <div class="c-page-title">领券中心</div>
    <p class="muted" style="margin-top: 6px">先领券，再下单。演示环境里优惠券即领即用。</p>

    <div class="c-toolbar">
      <button class="chip" :class="{ active: tab === 'available' }" type="button" @click="tab = 'available'">可领取</button>
      <button class="chip" :class="{ active: tab === 'mine' }" type="button" @click="tab = 'mine'">我的券</button>
    </div>

    <div v-if="loading">
      <el-skeleton animated :rows="5" />
    </div>
    <div v-else-if="tab === 'available'" class="coupon-grid">
      <article v-for="coupon in available" :key="coupon.id" class="coupon-card">
        <div class="coupon-value">
          <strong v-if="coupon.type === 1">¥{{ money(coupon.discountAmount) }}</strong>
          <strong v-else>{{ (Number(coupon.discountRate) * 10).toFixed(1) }}折</strong>
          <span>满 {{ money(coupon.thresholdAmount) }} 可用</span>
        </div>
        <div class="coupon-body">
          <div class="strong">{{ coupon.name }}</div>
          <div class="tiny muted">剩余 {{ coupon.remain }} / {{ coupon.total }} 张</div>
          <div class="tiny muted">有效期至 {{ shortTime(coupon.validEnd) }}</div>
        </div>
        <button class="c-btn c-btn-primary c-btn-sm" type="button" :disabled="coupon.received" @click="receive(coupon)">
          {{ coupon.received ? '已领取' : '立即领取' }}
        </button>
      </article>
      <EmptyBlock v-if="!available.length" title="暂时没有可领的券" desc="摊主正在准备下一波活动。" />
    </div>
    <div v-else class="coupon-grid">
      <article v-for="coupon in mine" :key="coupon.id" class="coupon-card mine" :class="{ used: coupon.status === 1 }">
        <div class="coupon-value">
          <strong v-if="coupon.type === 1">¥{{ money(coupon.discountAmount) }}</strong>
          <strong v-else>{{ (Number(coupon.discountRate) * 10).toFixed(1) }}折</strong>
          <span>满 {{ money(coupon.thresholdAmount) }} 可用</span>
        </div>
        <div class="coupon-body">
          <div class="strong">{{ coupon.couponName }}</div>
          <div class="tiny muted">{{ coupon.expireTime ? `有效期至 ${shortTime(coupon.expireTime)}` : '长期有效' }}</div>
          <div class="tiny muted">{{ ['未使用', '已使用', '已过期', '锁定中'][coupon.status] || '未使用' }}</div>
        </div>
        <span class="badge" :class="coupon.status === 1 ? '' : 'badge-wine'">
          {{ ['未使用', '已使用', '已过期', '锁定中'][coupon.status] || '未使用' }}
        </span>
      </article>
      <EmptyBlock v-if="!mine.length" title="还没有券" desc="去可领取里看看，或者下单后使用。" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { couponApi } from '../../api'
import { money, shortTime } from '../../api/http'

const tab = ref('available')
const loading = ref(true)
const available = ref([])
const mine = ref([])

async function load() {
  loading.value = true
  try {
    if (tab.value === 'available') {
      const res = await couponApi.available()
      available.value = res.data || []
    } else {
      const res = await couponApi.mine()
      mine.value = res.data || []
    }
  } finally {
    loading.value = false
  }
}

async function receive(coupon) {
  try {
    await couponApi.receive(coupon.id)
    coupon.received = true
    ElMessage.success('领取成功，下单时可用')
  } catch (e) {
    // 拦截器提示
  }
}

watch(tab, load)
onMounted(load)
</script>

<style scoped>
.coupon-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}
.coupon-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 16px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-c);
  padding: 18px;
  overflow: hidden;
  min-width: 0;
}
.coupon-card::before {
  content: "";
  position: absolute;
  left: 108px;
  top: 12px;
  bottom: 12px;
  border-left: 1px dashed var(--line);
}
.coupon-card.used {
  opacity: 0.62;
}
.coupon-value {
  width: 86px;
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
  color: var(--wine);
}
.coupon-value strong {
  font-size: 30px;
  line-height: 1;
  letter-spacing: -0.04em;
}
.coupon-value span {
  font-size: 10px;
  color: var(--muted);
}
.coupon-body {
  flex: 1 1 auto;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding-left: 8px;
}
.coupon-card .c-btn {
  flex: 0 0 auto;
}
@media (max-width: 760px) {
  .coupon-grid { grid-template-columns: 1fr; }
  .coupon-card { gap: 10px; }
  .coupon-card::before { left: 92px; }
  .coupon-value { width: 72px; }
  .coupon-value strong { font-size: 24px; }
}
</style>