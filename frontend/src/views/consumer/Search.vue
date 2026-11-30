<template>
  <div class="c-container c-page">
    <div class="c-page-title">搜索夜市</div>
    <p class="muted" style="margin-top: 6px">找一杯柠檬茶，或者一份刚出炉的烧烤。</p>

    <div class="c-toolbar">
      <div class="c-search" style="max-width: 560px">
        <span class="muted">⌕</span>
        <input v-model="keyword" placeholder="输入商品名、口味或关键词" @keyup.enter="search" />
      </div>
      <button class="c-btn c-btn-primary c-btn-sm" type="button" @click="search">搜索</button>
      <span class="tiny muted">共 {{ total }} 个结果</span>
    </div>

    <div class="c-toolbar" style="margin-top: 0">
      <span class="tiny muted">试试：</span>
      <button v-for="word in hotWords" :key="word" class="chip" type="button" @click="quick(word)">{{ word }}</button>
    </div>

    <div v-if="loading" class="c-grid-products">
      <el-skeleton v-for="i in 8" :key="i" animated :rows="3" />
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
    <EmptyBlock v-else title="没有搜到" desc="换一个关键词，或者去市集里随便逛逛。" />

    <div v-if="total > size" class="center" style="margin-top: 26px">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="size"
        :current-page="page"
        @current-change="changePage"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ProductCard from '../../components/ProductCard.vue'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { productApi } from '../../api'
import { useAuthStore } from '../../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const keyword = ref(String(route.query.keyword || ''))
const products = ref([])
const total = ref(0)
const page = ref(1)
const size = 20
const loading = ref(true)
const hotWords = ['柠檬茶', '烧烤', '鸭屎香', '手作', '小吃']

function goStall(stallId) {
  if (stallId) router.push(`/stalls/${stallId}`)
}

async function load() {
  loading.value = true
  try {
    const res = await productApi.search({
      page: page.value,
      size,
      keyword: keyword.value || undefined
    })
    products.value = res.data?.list || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  router.replace({ path: '/search', query: keyword.value ? { keyword: keyword.value } : {} })
  load()
}

function quick(word) {
  keyword.value = word
  search()
}

function changePage(value) {
  page.value = value
  load()
}

watch(() => route.query.keyword, (value) => {
  keyword.value = String(value || '')
  if (!auth.isLogin && !value) return
  page.value = 1
  load()
})

onMounted(load)
</script>