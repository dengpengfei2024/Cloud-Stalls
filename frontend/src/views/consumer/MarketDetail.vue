<template>
  <div class="c-container c-page">
    <div v-if="loading" class="c-card">
      <el-skeleton animated :rows="5" />
    </div>
    <template v-else-if="market">
      <div class="market-head">
        <div>
          <div class="c-page-title">{{ market.name }}</div>
          <p class="muted" style="margin-top: 8px">{{ market.address }}</p>
          <p class="small muted" style="margin-top: 6px; max-width: 720px">{{ market.intro }}</p>
        </div>
        <div class="market-stats">
          <div><strong>{{ market.stallCount }}</strong><span>摊位</span></div>
          <div><strong>{{ market.openStallCount }}</strong><span>今日出摊</span></div>
          <div><strong>{{ market.openTime?.slice(0, 5) }}</strong><span>开市</span></div>
        </div>
      </div>

      <div class="c-toolbar">
        <button
          v-for="item in categories"
          :key="item"
          class="chip"
          :class="{ active: category === item }"
          type="button"
          @click="category = item"
        >{{ item }}</button>
        <div class="grow"></div>
        <span class="tiny muted">{{ filteredStalls.length }} 个摊位</span>
      </div>

      <div v-if="filteredStalls.length" class="c-grid-stalls">
        <StallCard
          v-for="stall in filteredStalls"
          :key="stall.id"
          :stall="stall"
          @open="router.push(`/stalls/${stall.id}`)"
        />
      </div>
      <EmptyBlock v-else title="这个分类今晚没有摊位" desc="换个分类，或者看看全部摊位。" />
    </template>
    <EmptyBlock v-else title="市集不存在" desc="可能已经关闭，去看看其他市集吧。" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import StallCard from '../../components/StallCard.vue'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { marketApi, stallApi } from '../../api'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const market = ref(null)
const stalls = ref([])
const category = ref('全部')
const categories = ['全部', '美食', '饮品', '文创', '服务']

const filteredStalls = computed(() => {
  if (category.value === '全部') return stalls.value
  return stalls.value.filter((s) => s.category === category.value)
})

async function load() {
  loading.value = true
  try {
    const [marketRes, stallRes] = await Promise.all([
      marketApi.detail(route.params.id),
      stallApi.page({ page: 1, size: 50, marketId: route.params.id })
    ])
    market.value = marketRes.data
    stalls.value = stallRes.data?.list || []
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.market-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  padding: 8px 0 26px;
  border-bottom: 1px solid var(--line);
}
.market-stats {
  display: flex;
  gap: 24px;
  flex: 0 0 auto;
}
.market-stats div {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}
.market-stats strong {
  font-family: var(--font-mono);
  font-size: 24px;
  font-weight: 500;
  line-height: 1.1;
}
.market-stats span {
  font-size: 10px;
  color: var(--muted);
  letter-spacing: 0.12em;
}
@media (max-width: 760px) {
  .market-head { flex-direction: column; align-items: flex-start; }
  .market-stats { width: 100%; justify-content: space-between; }
  .market-stats div { align-items: flex-start; }
}
</style>