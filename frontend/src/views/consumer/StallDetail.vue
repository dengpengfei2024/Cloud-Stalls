<template>
  <div class="c-container c-page">
    <div v-if="loading" class="c-card">
      <el-skeleton animated :rows="6" />
    </div>
    <template v-else-if="stall">
      <section class="stall-hero">
        <div class="stall-hero-main">
          <div class="stall-avatar lg">{{ stall.name.slice(0, 1) }}</div>
          <div class="grow">
            <div class="row gap-8 wrap">
              <h1 class="c-page-title">{{ stall.name }}</h1>
              <span class="badge" :class="stall.openToday ? 'badge-green' : ''">
                {{ stall.openToday ? '今日出摊' : '今日休息' }}
              </span>
              <span class="badge badge-wine">信用 {{ stall.creditScore }}</span>
            </div>
            <p class="muted small" style="margin-top: 8px">
              {{ stall.marketName }} · {{ stall.zoneName || '市集摊位' }} · {{ stall.code }}
            </p>
            <p class="small" style="margin-top: 8px; max-width: 700px">{{ stall.intro }}</p>
          </div>
        </div>
        <div class="stall-hero-side">
          <button class="c-btn c-btn-outline c-btn-sm" type="button" @click="traceVisible = true">查看资质</button>
          <button class="c-btn c-btn-outline c-btn-sm" type="button" @click="follow">
            {{ followed ? '已关注' : '关注摊位' }}
          </button>
        </div>
      </section>

      <div class="stall-layout">
        <div class="stall-main">
          <div class="c-section-head" style="margin-top: 30px">
            <div>
              <div class="c-section-title">今晚菜单</div>
              <div class="c-section-sub">现做现取，下单后按取餐号领取。</div>
            </div>
            <span class="tiny muted">{{ products.length }} 个商品</span>
          </div>

          <div v-if="products.length" class="c-grid-products">
            <ProductCard
              v-for="product in products"
              :key="product.id"
              :product="product"
              @add="addToCart(product)"
              @open="addToCart(product)"
            />
          </div>
          <EmptyBlock v-else title="菜单准备中" desc="摊主还没有上架今晚的商品。" />

          <div class="c-section-head" style="margin-top: 36px">
            <div>
              <div class="c-section-title">选择取餐时段</div>
              <div class="c-section-sub">每个时段有产能上限，售完即止。</div>
            </div>
          </div>
          <div class="c-toolbar" style="margin-top: 0">
            <button
              v-for="day in days"
              :key="day.value"
              class="chip"
              :class="{ active: date === day.value }"
              type="button"
              @click="changeDate(day.value)"
            >{{ day.label }}</button>
          </div>
          <div v-if="slots.length" class="slot-grid">
            <button
              v-for="slot in slots"
              :key="slot.id"
              class="slot-card"
              :class="{ active: selectedSlot?.id === slot.id, soldout: slot.remain <= 0 }"
              type="button"
              :disabled="slot.remain <= 0"
              @click="selectedSlot = slot"
            >
              <strong>{{ slot.startTime?.slice(0, 5) }} – {{ slot.endTime?.slice(0, 5) }}</strong>
              <span>余 {{ slot.remain }} / {{ slot.capacity }} 单</span>
            </button>
          </div>
          <EmptyBlock v-else title="这个日期没有时段" desc="换一天看看，或者联系摊主。" />
        </div>

        <aside class="order-panel">
          <div class="panel-kicker">Your Order</div>
          <div class="panel-title" style="font-size: 20px">已选 {{ cartCount }} 件</div>
          <div v-if="cartItems.length" class="cart-list">
            <div v-for="item in cartItems" :key="item.product.id" class="cart-item">
              <div class="grow">
                <div class="strong small ellipsis">{{ item.product.name }}</div>
                <div class="tiny muted">¥{{ money(item.product.price) }}</div>
              </div>
              <div class="qty">
                <button type="button" @click="changeQty(item.product, -1)">−</button>
                <span>{{ item.qty }}</span>
                <button type="button" @click="changeQty(item.product, 1)">＋</button>
              </div>
            </div>
          </div>
          <div v-else class="empty-cart">还没有选商品，从左侧菜单里加几样吧。</div>

          <div class="order-divider"></div>
          <div v-if="slots.length" class="slot-summary">
            <span class="tiny muted">取餐时段</span>
            <strong class="small">{{ selectedSlot ? `${selectedSlot.startTime?.slice(0, 5)} – ${selectedSlot.endTime?.slice(0, 5)}` : '未选择' }}</strong>
          </div>

          <div class="coupon-select">
            <span class="tiny muted">优惠券</span>
            <el-select v-model="selectedCouponId" placeholder="选择优惠券" clearable size="small" style="width: 100%">
              <el-option
                v-for="coupon in coupons"
                :key="coupon.id"
                :label="`${coupon.name}（满${money(coupon.thresholdAmount)}减${money(coupon.discountAmount || 0)}）`"
                :value="coupon.id"
              />
            </el-select>
          </div>

          <div class="order-total">
            <div class="row-between tiny muted"><span>商品小计</span><span>¥{{ money(total) }}</span></div>
            <div class="row-between tiny muted" style="margin-top: 6px"><span>优惠</span><span>-¥{{ money(discount) }}</span></div>
            <div class="row-between" style="margin-top: 12px; align-items: baseline">
              <span class="small">应付</span>
              <span class="price" style="font-size: 28px">{{ money(payAmount) }}</span>
            </div>
          </div>

          <button
            class="c-btn c-btn-primary full"
            type="button"
            style="margin-top: 16px; height: 46px"
            :disabled="submitting || !cartItems.length || !selectedSlot"
            @click="submitOrder"
          >
            {{ submitting ? '提交中…' : '立即下单' }}
          </button>
          <div class="tiny muted center" style="margin-top: 8px">演示环境：下单后将自动模拟支付</div>
        </aside>
      </div>
    </template>
    <EmptyBlock v-else title="摊位不存在" desc="可能已经关闭，去逛逛其他摊位吧。" />

    <el-dialog v-model="traceVisible" title="摊位资质与信用" width="520px">
      <div v-if="trace">
        <div class="row-between" style="padding: 10px 0; border-bottom: 1px solid var(--line)">
          <span class="muted">信用等级</span><strong>{{ trace.creditLevel }} · {{ trace.creditScore }}</strong>
        </div>
        <div v-for="cert in trace.certificates || []" :key="cert.certType" class="row-between" style="padding: 10px 0; border-bottom: 1px solid var(--line)">
          <span class="muted">{{ cert.certName }}</span>
          <span class="small">{{ cert.expireDate || '长期有效' }} · {{ cert.status === 1 ? '有效' : cert.status === 2 ? '即将到期' : '已过期' }}</span>
        </div>
      </div>
    </el-dialog>

    <el-dialog v-model="successVisible" title="下单成功" width="420px" :close-on-click-modal="false">
      <div class="center" style="padding: 8px 0 18px">
        <div class="success-mark">✓</div>
        <div style="font-size: 20px; font-weight: 800; margin-top: 10px">订单已支付</div>
        <p class="muted small" style="margin-top: 6px">订单号 {{ successOrderNo }}</p>
        <p class="muted small">摊主接单后会更新取餐号，请留意订单详情。</p>
      </div>
      <div class="row gap-8">
        <button class="c-btn c-btn-outline full" type="button" @click="successVisible = false">继续逛</button>
        <button class="c-btn c-btn-primary full" type="button" @click="goOrder">查看订单</button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ProductCard from '../../components/ProductCard.vue'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { couponApi, followApi, orderApi, stallApi } from '../../api'
import { money, newIdempotencyKey } from '../../api/http'
import { useAuthStore } from '../../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const stall = ref(null)
const products = ref([])
const slots = ref([])
const date = ref('')
const selectedSlot = ref(null)
const cart = ref({})
const coupons = ref([])
const selectedCouponId = ref(null)
const submitting = ref(false)
const successVisible = ref(false)
const successOrderNo = ref('')
const traceVisible = ref(false)
const trace = ref(null)
const followed = ref(false)

function dayString(offset) {
  const d = new Date()
  d.setDate(d.getDate() + offset)
  return d.toISOString().slice(0, 10)
}
const days = [
  { label: '今天', value: dayString(0) },
  { label: '明天', value: dayString(1) },
  { label: '后天', value: dayString(2) },
  { label: '大后天', value: dayString(3) }
]

const cartItems = computed(() =>
  Object.values(cart.value).filter((item) => item.qty > 0)
)
const cartCount = computed(() => cartItems.value.reduce((sum, item) => sum + item.qty, 0))
const total = computed(() =>
  cartItems.value.reduce((sum, item) => sum + Number(item.product.price) * item.qty, 0)
)
const discount = computed(() => {
  if (!selectedCouponId.value) return 0
  const coupon = coupons.value.find((c) => c.id === selectedCouponId.value)
  if (!coupon) return 0
  if (Number(total.value) < Number(coupon.thresholdAmount || 0)) return 0
  if (Number(coupon.type) === 1) return Math.min(Number(coupon.discountAmount || 0), total.value)
  if (Number(coupon.type) === 2) {
    const rate = 1 - Number(coupon.discountRate || 1)
    return Math.max(0, Math.min(total.value, total.value * rate))
  }
  return 0
})
const payAmount = computed(() => Math.max(0, total.value - discount.value))

function addToCart(product) {
  if (!cart.value[product.id]) {
    cart.value[product.id] = { product, qty: 1 }
  } else {
    cart.value[product.id].qty += 1
  }
  ElMessage.success(`已加入：${product.name}`)
}

function changeQty(product, delta) {
  const item = cart.value[product.id]
  if (!item) return
  item.qty += delta
  if (item.qty <= 0) delete cart.value[product.id]
}

async function changeDate(value) {
  date.value = value
  selectedSlot.value = null
  await loadSlots()
}

async function loadSlots() {
  const res = await stallApi.slots(route.params.id, date.value)
  slots.value = res.data || []
  selectedSlot.value = slots.value.find((s) => s.remain > 0) || null
}

async function loadCoupons() {
  if (!auth.isLogin) return
  try {
    const res = await couponApi.available({ stallId: route.params.id })
    coupons.value = res.data || []
  } catch (e) {
    coupons.value = []
  }
}

async function follow() {
  if (!auth.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    if (followed.value) {
      await followApi.unfollow(route.params.id)
      followed.value = false
    } else {
      await followApi.follow(Number(route.params.id))
      followed.value = true
    }
  } catch (e) {
    // 拦截器提示
  }
}

async function submitOrder() {
  if (!auth.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!selectedSlot.value) {
    ElMessage.warning('请选择取餐时段')
    return
  }
  submitting.value = true
  try {
    const items = cartItems.value.map((item) => ({
      productId: item.product.id,
      quantity: item.qty
    }))
    const res = await orderApi.create(
      {
        stallId: Number(route.params.id),
        slotId: selectedSlot.value.id,
        items,
        userCouponId: selectedCouponId.value || null,
        remark: 'Web 演示下单'
      },
      newIdempotencyKey('order')
    )
    successOrderNo.value = res.data.orderNo
    await orderApi.pay(successOrderNo.value)
    await orderApi.mockSuccess(successOrderNo.value)
    successVisible.value = true
    cart.value = {}
    selectedCouponId.value = null
    await loadSlots()
  } catch (e) {
    // 拦截器提示
  } finally {
    submitting.value = false
  }
}

function goOrder() {
  successVisible.value = false
  router.push(`/orders/${successOrderNo.value}`)
}

async function load() {
  loading.value = true
  date.value = days[1].value
  try {
    const [stallRes, productRes, traceRes] = await Promise.all([
      stallApi.detail(route.params.id),
      stallApi.products(route.params.id),
      stallApi.trace(route.params.id)
    ])
    stall.value = stallRes.data
    products.value = productRes.data || []
    trace.value = traceRes.data
    await loadSlots()
    await loadCoupons()
    if (auth.isLogin) {
      try {
        const follows = await followApi.list()
        followed.value = (follows.data || []).some((f) => Number(f.stallId) === Number(route.params.id))
      } catch (e) {
        followed.value = false
      }
    }
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.stall-hero {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  padding: 10px 0 24px;
  border-bottom: 1px solid var(--line);
}
.stall-hero-main {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  min-width: 0;
}
.stall-avatar.lg {
  width: 72px;
  height: 72px;
  border-radius: 22px;
  font-size: 26px;
}
.stall-hero-side {
  display: flex;
  gap: 8px;
  flex: 0 0 auto;
}
.stall-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 28px;
  align-items: start;
}
.stall-main {
  min-width: 0;
}
.order-panel {
  position: sticky;
  top: 90px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-c);
  padding: 20px;
  box-shadow: var(--shadow-soft);
}
.cart-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 260px;
  overflow: auto;
  margin-top: 10px;
}
.cart-item {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.qty {
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid var(--line);
  border-radius: 999px;
  padding: 2px 4px;
  flex: 0 0 auto;
}
.qty button {
  width: 24px;
  height: 24px;
  border: 0;
  background: transparent;
  border-radius: 50%;
  cursor: pointer;
  color: var(--wine);
  font-size: 15px;
}
.qty button:hover {
  background: var(--wine-soft);
}
.qty span {
  min-width: 16px;
  text-align: center;
  font-family: var(--font-mono);
  font-size: 12px;
}
.empty-cart {
  margin-top: 12px;
  padding: 16px;
  border: 1px dashed var(--line);
  border-radius: 12px;
  color: var(--muted);
  font-size: 12px;
  text-align: center;
}
.order-divider {
  height: 1px;
  background: var(--line);
  margin: 16px 0;
}
.slot-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}
.coupon-select {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.order-total {
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}
.slot-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}
.slot-card {
  border: 1px solid var(--line);
  background: var(--surface);
  border-radius: 12px;
  padding: 12px;
  text-align: left;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.slot-card strong {
  font-family: var(--font-mono);
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
}
.slot-card span {
  font-size: 11px;
  color: var(--muted);
}
.slot-card.active {
  border-color: var(--wine);
  background: var(--wine-wash);
  box-shadow: inset 0 0 0 1px var(--wine);
}
.slot-card.soldout {
  opacity: 0.45;
  cursor: not-allowed;
}
.success-mark {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  background: var(--green-soft);
  color: var(--green);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  margin: 0 auto;
  font-weight: 700;
}
@media (max-width: 1000px) {
  .stall-layout { grid-template-columns: 1fr; }
  .order-panel { position: static; }
}
@media (max-width: 760px) {
  .stall-hero { flex-direction: column; }
  .stall-hero-side { width: 100%; }
  .stall-hero-side .c-btn { flex: 1; }
  .slot-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>