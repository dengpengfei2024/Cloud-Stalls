<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">内容审核</div>
        <div class="page-head-desc">打卡笔记先审后发。通过后进入 C 端信息流，屏蔽后不再展示。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <div class="filter-bar">
      <button class="swiss-btn" :class="{ primary: statusFilter === 0 }" type="button" @click="setStatus(0)">待审核</button>
      <button class="swiss-btn" :class="{ primary: statusFilter === 1 }" type="button" @click="setStatus(1)">已发布</button>
      <button class="swiss-btn" :class="{ primary: statusFilter === 2 }" type="button" @click="setStatus(2)">已屏蔽</button>
      <button class="swiss-btn" :class="{ primary: statusFilter === null }" type="button" @click="setStatus(null)">全部</button>
      <div class="spacer"></div>
      <span class="console-note">共 {{ total }} 条</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>笔记内容</th><th>用户</th><th>摊位</th><th>点赞</th><th>状态</th><th>时间</th><th class="right">操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="post in posts" :key="post.id">
            <td style="max-width: 360px"><div class="clamp-2">{{ post.content }}</div></td>
            <td class="mono">{{ post.userId }}</td>
            <td>{{ post.stallName || '—' }}</td>
            <td class="mono">{{ post.likeCount }}</td>
            <td>
              <span class="order-status" :class="post.status === 1 ? 'status-1' : post.status === 2 ? 'status-8' : 'status-0'">
                {{ ['待审核', '已发布', '已屏蔽'][post.status] }}
              </span>
            </td>
            <td class="muted">{{ shortTime(post.createTime) }}</td>
            <td>
              <div class="row-actions" style="justify-content: flex-end">
                <button v-if="post.status !== 1" class="swiss-btn primary" type="button" @click="audit(post, 1)">通过</button>
                <button v-if="post.status !== 2" class="swiss-btn danger" type="button" @click="audit(post, 2)">屏蔽</button>
              </div>
            </td>
          </tr>
          <tr v-if="!posts.length"><td colspan="7" class="muted">暂无内容。</td></tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { postApi } from '../../api'
import { shortTime } from '../../api/http'

const posts = ref([])
const total = ref(0)
const statusFilter = ref(0)

async function load() {
  const res = await postApi.adminPage({ page: 1, size: 100, status: statusFilter.value ?? undefined })
  posts.value = res.data?.list || []
  total.value = res.data?.total || 0
}

function setStatus(value) {
  statusFilter.value = value
  load()
}

async function audit(post, status) {
  await postApi.audit(post.id, status)
  ElMessage.success(status === 1 ? '已通过发布' : '已屏蔽')
  await load()
}

onMounted(load)
</script>