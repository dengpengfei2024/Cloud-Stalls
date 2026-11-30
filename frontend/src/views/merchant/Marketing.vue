<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">券与活动</div>
        <div class="page-head-desc">发放优惠券、发布摊位活动。领券走 Redis Lua，库存不会超发。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
        <button class="swiss-btn primary" type="button" @click="couponVisible = true">＋ 新建优惠券</button>
      </div>
    </div>

    <div class="grid-2" style="align-items: start">
      <section class="panel">
        <div class="panel-title">
          <span>优惠券</span>
          <span class="tiny muted">{{ coupons.length }} 张</span>
        </div>
        <div v-for="coupon in coupons" :key="coupon.id" class="coupon-row">
          <div class="grow" style="min-width: 0">
            <div class="strong small ellipsis">{{ coupon.name }}</div>
            <div class="row-sub">
              满 {{ money(coupon.thresholdAmount) }} 减 {{ money(coupon.discountAmount) }} ·
              剩余 {{ coupon.remain }}/{{ coupon.total }}
            </div>
          </div>
          <span class="order-status" :class="coupon.status === 1 ? 'status-1' : 'status-6'">
            {{ coupon.status === 1 ? '发放中' : '已停发' }}
          </span>
          <button class="swiss-btn ghost" type="button" @click="toggleCoupon(coupon)">
            {{ coupon.status === 1 ? '停发' : '恢复' }}
          </button>
        </div>
        <div v-if="!coupons.length" class="console-note">还没有优惠券，建一张满减券试试。</div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>摊位活动</span>
          <button class="swiss-btn ghost" type="button" @click="activityVisible = true">＋ 发布活动</button>
        </div>
        <div v-for="activity in activities" :key="activity.id" class="coupon-row">
          <div class="grow" style="min-width: 0">
            <div class="strong small ellipsis">{{ activity.title }}</div>
            <div class="row-sub ellipsis">{{ activity.content }}</div>
            <div class="row-sub">{{ shortTime(activity.startTime) }} → {{ shortTime(activity.endTime) }}</div>
          </div>
          <span class="order-status" :class="activity.status === 1 ? 'status-1' : 'status-6'">
            {{ activity.status === 1 ? '进行中' : '已结束' }}
          </span>
        </div>
        <div v-if="!activities.length" class="console-note">还没有活动，发布一个今晚的限定活动。</div>
      </section>
    </div>

    <el-dialog v-model="couponVisible" title="新建优惠券" width="560px">
      <el-form label-position="top">
        <div class="grid-2">
          <el-form-item label="券名称"><el-input v-model="couponForm.name" placeholder="例如：满 20 减 5" /></el-form-item>
          <el-form-item label="类型">
            <el-select v-model="couponForm.type" style="width: 100%">
              <el-option label="满减" :value="1" />
              <el-option label="折扣" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="门槛金额"><el-input-number v-model="couponForm.thresholdAmount" :min="0" :precision="2" style="width: 100%" /></el-form-item>
          <el-form-item label="满减金额"><el-input-number v-model="couponForm.discountAmount" :min="0" :precision="2" style="width: 100%" /></el-form-item>
          <el-form-item label="折扣率（0.85 = 85 折）"><el-input-number v-model="couponForm.discountRate" :min="0.1" :max="1" :step="0.05" :precision="2" style="width: 100%" /></el-form-item>
          <el-form-item label="发行量"><el-input-number v-model="couponForm.total" :min="1" :step="10" style="width: 100%" /></el-form-item>
          <el-form-item label="每人限领"><el-input-number v-model="couponForm.perUserLimit" :min="1" style="width: 100%" /></el-form-item>
        </div>
        <div class="grid-2">
          <el-form-item label="生效时间">
            <el-date-picker v-model="couponForm.validStart" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
          </el-form-item>
          <el-form-item label="失效时间">
            <el-date-picker v-model="couponForm.validEnd" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="couponVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="createCoupon">发布</button>
      </template>
    </el-dialog>

    <el-dialog v-model="activityVisible" title="发布摊位活动" width="520px">
      <el-form label-position="top">
        <el-form-item label="活动标题"><el-input v-model="activityForm.title" /></el-form-item>
        <el-form-item label="活动内容"><el-input v-model="activityForm.content" type="textarea" :rows="3" maxlength="500" /></el-form-item>
        <div class="grid-2">
          <el-form-item label="开始时间"><el-date-picker v-model="activityForm.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" /></el-form-item>
          <el-form-item label="结束时间"><el-date-picker v-model="activityForm.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <button class="swiss-btn" type="button" @click="activityVisible = false">取消</button>
        <button class="swiss-btn primary" type="button" @click="createActivity">发布</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { contentApi, couponApi } from '../../api'
import { money, shortTime } from '../../api/http'

const coupons = ref([])
const activities = ref([])
const couponVisible = ref(false)
const activityVisible = ref(false)
const couponForm = reactive({
  name: '',
  type: 1,
  thresholdAmount: 20,
  discountAmount: 5,
  discountRate: 0.85,
  total: 100,
  perUserLimit: 1,
  validStart: '',
  validEnd: ''
})
const activityForm = reactive({ title: '', content: '', startTime: '', endTime: '' })

function pad(n) { return String(n).padStart(2, '0') }
function dateTime(offsetDays, hour) {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(hour)}:00:00`
}

async function load() {
  const [couponRes, activityRes] = await Promise.allSettled([
    couponApi.merchantList(),
    contentApi.merchantActivities()
  ])
  if (couponRes.status === 'fulfilled') coupons.value = couponRes.value.data || []
  if (activityRes.status === 'fulfilled') activities.value = activityRes.value.data || []
}

async function createCoupon() {
  if (!couponForm.name.trim()) {
    ElMessage.warning('请填写券名称')
    return
  }
  const payload = {
    ...couponForm,
    validStart: couponForm.validStart || dateTime(0, 17),
    validEnd: couponForm.validEnd || dateTime(7, 23),
    discountRate: couponForm.type === 2 ? couponForm.discountRate : null,
    discountAmount: couponForm.type === 1 ? couponForm.discountAmount : null
  }
  await couponApi.merchantCreate(payload)
  ElMessage.success('优惠券已发布')
  couponVisible.value = false
  await load()
}

async function toggleCoupon(coupon) {
  await couponApi.merchantStatus(coupon.id, coupon.status === 1 ? 0 : 1)
  ElMessage.success('已更新')
  await load()
}

async function createActivity() {
  if (!activityForm.title.trim()) {
    ElMessage.warning('请填写活动标题')
    return
  }
  await contentApi.merchantCreateActivity({
    ...activityForm,
    marketId: 1,
    startTime: activityForm.startTime || dateTime(0, 18),
    endTime: activityForm.endTime || dateTime(0, 23)
  })
  ElMessage.success('活动已发布')
  activityVisible.value = false
  await load()
}

onMounted(load)
</script>

<style scoped>
.coupon-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #e7e1d6;
  min-width: 0;
}
.coupon-row:last-child { border-bottom: 0; }
</style>