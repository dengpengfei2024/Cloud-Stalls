<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-head-title">运维知识库</div>
        <div class="page-head-desc">关键词检索层：问题二元组 + 标题/标签/内容加权。后续接 Spring AI 时替换为 Embedding + LLM 生成。</div>
      </div>
      <div class="page-head-actions">
        <button class="swiss-btn" type="button" @click="load">刷新</button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-title">
        <span>问一个问题</span>
        <span class="tiny muted">RAG · RETRIEVAL LAYER</span>
      </div>
      <div class="row gap-8 wrap">
        <input v-model="question" class="swiss-input grow" style="min-width: 260px" placeholder="例如：库存对账差异怎么处理？" @keyup.enter="query" />
        <button class="swiss-btn primary" type="button" @click="query">检索</button>
      </div>
      <div v-if="results.length" class="result-list">
        <div v-for="item in results" :key="item.id" class="result-row">
          <div class="row-between">
            <strong>{{ item.title }}</strong>
            <span class="mono tiny muted">score {{ item.score }}</span>
          </div>
          <p class="small muted" style="margin-top: 6px">{{ item.snippet }}</p>
          <div class="mono tiny muted" style="margin-top: 4px">{{ item.source }}</div>
        </div>
      </div>
      <div v-else-if="queried" class="console-note" style="margin-top: 14px">没有命中，换个关键词试试。</div>
    </section>

    <section class="panel mt-24">
      <div class="panel-title">
        <span>知识文档</span>
        <span class="tiny muted">{{ docs.length }} 篇</span>
      </div>
      <div class="doc-grid">
        <article v-for="doc in docs" :key="doc.id" class="doc-card">
          <div class="mono tiny muted">{{ String(doc.id).padStart(3, '0') }}</div>
          <h3>{{ doc.title }}</h3>
          <p class="clamp-3">{{ doc.content }}</p>
          <div class="row gap-4 wrap" style="margin-top: 10px">
            <span v-for="tag in String(doc.tags || '').split(',').filter(Boolean)" :key="tag" class="badge">{{ tag }}</span>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { opsApi } from '../../api'

const docs = ref([])
const question = ref('')
const results = ref([])
const queried = ref(false)

async function load() {
  const res = await opsApi.knowledge()
  docs.value = res.data || []
}

async function query() {
  if (!question.value.trim()) return
  const res = await opsApi.queryKnowledge(question.value.trim())
  results.value = res.data || []
  queried.value = true
}

onMounted(load)
</script>

<style scoped>
.result-list {
  margin-top: 16px;
  border-top: 1px solid #e7e1d6;
}
.result-row {
  padding: 14px 0;
  border-bottom: 1px solid #e7e1d6;
}
.result-row:last-child { border-bottom: 0; }
.doc-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}
.doc-card {
  border: 1px solid #e7e1d6;
  background: #f7f3eb;
  padding: 16px;
  min-width: 0;
}
.doc-card h3 {
  font-size: 14px;
  font-weight: 700;
  margin: 8px 0;
}
.doc-card p {
  font-size: 12px;
  color: #756e64;
  line-height: 1.7;
}
.mt-24 { margin-top: 24px; }
@media (max-width: 1000px) {
  .doc-grid { grid-template-columns: 1fr; }
}
</style>