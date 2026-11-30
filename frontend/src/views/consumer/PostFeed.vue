<template>
  <div class="c-container c-page">
    <div class="row-between wrap" style="align-items: flex-end">
      <div>
        <div class="c-page-title">打卡笔记</div>
        <p class="muted" style="margin-top: 6px">看看今晚大家都在吃什么，也记录你的夜市时刻。</p>
      </div>
      <button class="c-btn c-btn-primary" type="button" @click="openPublish">
        {{ auth.isLogin ? '写一条笔记' : '登录后发布' }}
      </button>
    </div>

    <div class="c-toolbar">
      <button
        v-for="item in filters"
        :key="item.value"
        class="chip"
        :class="{ active: marketId === item.value }"
        type="button"
        @click="changeMarket(item.value)"
      >{{ item.label }}</button>
      <div class="grow"></div>
      <span class="tiny muted">{{ total }} 条笔记</span>
    </div>

    <div v-if="loading" class="c-grid-posts">
      <el-skeleton v-for="i in 6" :key="i" animated :rows="4" />
    </div>
    <div v-else-if="posts.length" class="c-grid-posts">
      <article v-for="post in posts" :key="post.id" class="post-card">
        <div class="post-image">{{ post.stallName?.slice(0, 2) || '夜市' }}</div>
        <div class="post-body">
          <div class="row gap-8" style="margin-bottom: 8px">
            <div class="post-avatar">{{ String(post.userId).slice(-2) }}</div>
            <div class="grow">
              <div class="small strong ellipsis">摊友 {{ String(post.userId).slice(-2) }}</div>
              <div class="tiny muted ellipsis">{{ post.stallName || '云上小摊' }}</div>
            </div>
          </div>
          <p class="post-content clamp-3">{{ post.content }}</p>
          <div class="post-foot">
            <span>{{ shortTime(post.createTime) }}</span>
            <button class="like-btn" :class="{ liked: post.liked }" type="button" @click="toggleLike(post)">
              ♡ {{ post.likeCount }}
            </button>
          </div>
        </div>
      </article>
    </div>
    <EmptyBlock v-else title="还没有笔记" desc="成为第一个记录夜市的人。" />

    <div v-if="total > size" class="center" style="margin-top: 26px">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="changePage" />
    </div>

    <el-dialog v-model="publishVisible" title="写一条夜市笔记" width="520px">
      <el-input
        v-model="content"
        type="textarea"
        :rows="5"
        maxlength="500"
        show-word-limit
        placeholder="今晚吃了什么？排队久吗？推荐哪一家？"
      />
      <div class="row gap-8" style="margin-top: 12px">
        <el-select v-model="postStallId" placeholder="关联摊位（可选）" clearable style="flex: 1">
          <el-option v-for="stall in stalls" :key="stall.id" :label="stall.name" :value="stall.id" />
        </el-select>
      </div>
      <template #footer>
        <button class="c-btn c-btn-outline c-btn-sm" type="button" @click="publishVisible = false">取消</button>
        <button class="c-btn c-btn-primary c-btn-sm" type="button" :disabled="publishing" @click="publish">
          {{ publishing ? '发布中…' : '发布笔记' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import EmptyBlock from '../../components/EmptyBlock.vue'
import { postApi, stallApi } from '../../api'
import { shortTime } from '../../api/http'
import { useAuthStore } from '../../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(true)
const posts = ref([])
const total = ref(0)
const page = ref(1)
const size = 9
const marketId = ref(null)
const filters = [
  { label: '全部', value: null },
  { label: '星港夜市', value: 1 },
  { label: '老码头文创', value: 2 }
]
const publishVisible = ref(false)
const content = ref('')
const postStallId = ref(null)
const stalls = ref([])
const publishing = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await postApi.feed({ page: page.value, size, marketId: marketId.value || undefined })
    posts.value = res.data?.list || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function changeMarket(value) {
  marketId.value = value
  page.value = 1
  load()
}

function changePage(value) {
  page.value = value
  load()
}

function openPublish() {
  if (!auth.isLogin) {
    router.push({ path: '/login', query: { redirect: '/posts' } })
    return
  }
  publishVisible.value = true
}

async function publish() {
  if (!content.value.trim()) {
    ElMessage.warning('先写点什么吧')
    return
  }
  publishing.value = true
  try {
    await postApi.publish({
      content: content.value.trim(),
      marketId: 1,
      stallId: postStallId.value || null
    })
    ElMessage.success('已提交，等待管理员审核后展示')
    publishVisible.value = false
    content.value = ''
    postStallId.value = null
    await load()
  } finally {
    publishing.value = false
  }
}

async function toggleLike(post) {
  if (!auth.isLogin) {
    router.push({ path: '/login', query: { redirect: '/posts' } })
    return
  }
  try {
    if (post.liked) {
      await postApi.unlike(post.id)
      post.liked = false
      post.likeCount = Math.max(0, Number(post.likeCount) - 1)
    } else {
      await postApi.like(post.id)
      post.liked = true
      post.likeCount = Number(post.likeCount) + 1
    }
  } catch (e) {
    // 拦截器提示
  }
}

onMounted(async () => {
  await load()
  try {
    const res = await stallApi.page({ page: 1, size: 30 })
    stalls.value = res.data?.list || []
  } catch (e) {
    stalls.value = []
  }
})
</script>

<style scoped>
.post-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--wine-soft);
  color: var(--wine);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-family: var(--font-mono);
  flex: 0 0 auto;
}
.like-btn {
  border: 0;
  background: transparent;
  color: var(--muted);
  font-size: 12px;
  cursor: pointer;
  padding: 2px 4px;
  border-radius: 999px;
}
.like-btn:hover {
  color: var(--wine);
  background: var(--wine-soft);
}
.like-btn.liked {
  color: var(--wine);
}
</style>