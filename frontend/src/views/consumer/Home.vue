<template>
  <div class="c-container c-page">
    <section class="c-hero">
      <div class="c-hero-copy">
        <div class="c-hero-kicker">Tonight · 星港夜市</div>
        <h1 class="c-hero-title">今晚，去江边<br />吃一圈小摊。</h1>
        <p class="c-hero-desc">
          {{ stats.stalls }} 个摊位、现做小吃与冰饮，分时预约不排队。挑一个摊位，选好时段，
          下单后会拿到属于你的取餐号。
        </p>
        <div class="c-hero-actions">
          <button class="c-btn c-btn-light" type="button" @click="router.push('/markets')">开始逛市集</button>
          <button class="c-btn c-btn-ghost" type="button" @click="router.push('/posts')">看看大家吃什么</button>
        </div>
      </div>
      <div class="c-hero-side">
        <div class="c-hero-badge">
          <strong>{{ stats.stalls }}</strong>
          <span>STALLS TONIGHT</span>
          <div style="margin-top: 14px; font-size: 11px; letter-spacing: 0.14em">
            {{ stats.stalls }} 个摊位 · {{ stats.rank }} 个热榜摊位
          </div>
        </div>
      </div>
    </section>

    <section class="c-section">
      <div class="c-section-head">
        <div>
          <div class="c-section-title">先去哪个市集</div>
          <div class="c-section-sub">江边夜市与文创市集，今晚都有摊。</div>
        </div>
        <router-link to="/markets" class="c-link">全部市集 →</router-link>
      </div>
      <div v-if="loading" class="c-grid-stalls">
        <el-skeleton v-for="i in 3" :key="i" animated :rows="3" />
      </div>
      <div v-else-if="markets.length" class="c-grid-stalls">
        <article
          v-for="market in markets"
          :key="market.id"
          class="stall-card"
          @click="router.push(`/markets/${market.id}`)"
        >
          <div class="stall-card-head">
            <div class="stall-avatar">{{ market.name.slice(0, 1) }}</div>
            <div class="grow">
              <div class="stall-name ellipsis">{{ market.name }}</div>
              <div class="tiny muted ellipsis">{{ market.address }}</div>
            </div>
            <span class="badge badge-wine">{{ market.openTime?.slice(0, 5) }} 开市</span>
          </div>
          <p class="stall-desc clamp-2">{{ market.intro }}</p>
          <div class="stall-foot">
            <span>{{ market.stallCount }} 个摊位 · {{ market.openStallCount }} 个已出摊</span>
            <span class="c-link">进入 →</span>
          </div>
        </article>
      </div>
      <EmptyBlock v-else title="市集还没有开市" desc="稍后再来，或者先去笔记区逛逛。" />
    </section>

    <section class="c-section">
      <div class="c-section-head">
        <div>
          <div class="c-section-title">今晚吃什么</div>
          <div class="c-section-sub">从摊位菜单里挑几样，下单后按号取餐。</div>
        </div>
        <router-link to="/search" class="c-link">去搜索 →</router-link>
      </div>
      <div v-if="loading" class="c-grid-products">
        <el-skeleton v-for="i in 4" :key="i" animated :rows="3" />
      </div>
      <div v-else-if="products.length" class="c-grid-products">
        <ProductCard
          v-for="product in products"
          :key="product.id"
          :product="product"
          @open="goStall(product.stallId)"
          @add="goStall(product.stallId)"
        />
      </div>
      <EmptyBlock v-else title="菜单还在准备" desc="摊主正在上架今天的限定商品。" />
    </section>

    <section class="c-section">
      <div class="c-section-head">
        <div>
          <div class="c-section-title">今晚的摊位</div>
          <div class="c-section-sub">按信用分与出摊状态排序。</div>
        </div>
        <router-link to="/markets" class="c-link">查看全部 →</router-link>
      </div>
      <div class="c-grid-stalls">
        <StallCard
          v-for="stall in stalls.slice(0, 6)"
          :key="stall.id"
          :stall="stall"
          @open="goStall(stall.id)"
        />
      </div>
    </section>

    <section class="c-section">
      <div class="c-section-head">
        <div>
          <div class="c-section-title">夜市现场</div>
          <div class="c-section-sub">来自摊友的打卡笔记。</div>
        </div>
        <router-link to="/posts" class="c-link">更多笔记 →</router-link>
      </div>
      <div v-if="posts.length" class="c-grid-posts">
        <article v-for="post in posts.slice(0, 3)" :key="post.id" class="post-card">
          <div class="post-image">{{ post.stallName?.slice(0, 2) || '夜市' }}</div>
          <div class="post-body">
            <p class="post-content clamp-2">{{ post.content }}</p>
            <div class="post-foot">
              <span class="ellipsis">{{ post.stallName || '云上小摊' }}</span>
              <span>♡ {{ post.likeCount }}</span>
            </div>
          </div>
        </article>
      </div>
      <EmptyBlock v-else title="还没有笔记" desc="成为第一个记录夜市的人。" />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ProductCard from '../../components/ProductCard.vue'
import StallCard from '../../components/StallCard.vue'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { marketApi, productApi, stallApi, postApi, contentApi } from '../../api'

const router = useRouter()
const loading = ref(true)
const markets = ref([])
const stalls = ref([])
const products = ref([])
const posts = ref([])
const ranks = ref([])

const stats = computed(() => ({
  stalls: stalls.value.length || 11,
  orders: 6,
  rank: ranks.value.length
}))

function goStall(id) {
  router.push(`/stalls/${id}`)
}

async function load() {
  loading.value = true
  const [marketRes, stallRes, postRes, rankRes, foodRes, drinkRes, craftRes] = await Promise.allSettled([
    marketApi.page({ page: 1, size: 10 }),
    stallApi.page({ page: 1, size: 12 }),
    postApi.feed({ page: 1, size: 6 }),
    contentApi.hotRank({ limit: 5 }),
    stallApi.products(1),
    stallApi.products(5),
    stallApi.products(8)
  ])
  if (marketRes.status === 'fulfilled') markets.value = marketRes.value.data?.list || []
  if (stallRes.status === 'fulfilled') stalls.value = stallRes.value.data?.list || []
  const featured = []
  for (const result of [foodRes, drinkRes, craftRes]) {
    if (result.status === 'fulfilled') featured.push(...(result.value.data || []))
  }
  products.value = featured.slice(0, 8)
  if (postRes.status === 'fulfilled') posts.value = postRes.value.data?.list || []
  if (rankRes.status === 'fulfilled') ranks.value = rankRes.value.data || []
  loading.value = false
}

onMounted(load)
</script>