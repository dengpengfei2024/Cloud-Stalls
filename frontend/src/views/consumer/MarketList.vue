<template>
  <div class="c-container c-page">
    <div class="c-page-title">逛市集</div>
    <p class="muted" style="margin-top: 6px">选一个市集，再挑一家今晚想吃的摊位。</p>

    <div class="c-toolbar">
      <div class="c-search">
        <span class="muted">⌕</span>
        <input v-model="keyword" placeholder="搜索市集名称" @keyup.enter="load" />
      </div>
      <button class="c-btn c-btn-primary c-btn-sm" type="button" @click="load">搜索</button>
      <span class="tiny muted">共 {{ total }} 个市集</span>
    </div>

    <div v-if="loading" class="c-grid-stalls">
      <el-skeleton v-for="i in 4" :key="i" animated :rows="3" />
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
          <span class="badge" :class="market.status === 1 ? 'badge-green' : ''">
            {{ market.status === 1 ? '营业中' : '已关闭' }}
          </span>
        </div>
        <p class="stall-desc clamp-2">{{ market.intro || '一个值得逛的夜市。' }}</p>
        <div class="stall-foot">
          <span>{{ market.stallCount }} 个摊位 · 今日 {{ market.openStallCount }} 个出摊</span>
          <span class="c-link">进入市集 →</span>
        </div>
      </article>
    </div>
    <EmptyBlock v-else title="没有找到市集" desc="换个关键词试试。" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { marketApi } from '../../api'

const router = useRouter()
const keyword = ref('')
const loading = ref(true)
const markets = ref([])
const total = ref(0)

async function load() {
  loading.value = true
  try {
    const res = await marketApi.page({ page: 1, size: 50, keyword: keyword.value || undefined })
    markets.value = res.data?.list || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>