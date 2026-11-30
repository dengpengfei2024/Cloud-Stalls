<template>
  <div class="empty-block">
    <div class="empty-mark">{{ mark }}</div>
    <div class="empty-title">{{ title }}</div>
    <p class="empty-desc">{{ desc }}</p>
    <slot />
  </div>
</template>

<script setup>
defineProps({
  mark: { type: String, default: '／' },
  title: { type: String, default: '这里还没有内容' },
  desc: { type: String, default: '换个筛选条件，或者稍后再来看看。' }
})
</script>

<style scoped>
.empty-block {
  border: 1px dashed #d7cbb9;
  background: rgba(255, 253, 248, 0.6);
  border-radius: 16px;
  padding: 46px 20px;
  text-align: center;
}
.empty-mark {
  font-family: var(--font-mono);
  font-size: 34px;
  color: rgba(124, 31, 45, 0.35);
  line-height: 1;
}
.empty-title {
  margin-top: 12px;
  font-size: 16px;
  font-weight: 700;
}
.empty-desc {
  margin-top: 6px;
  color: var(--muted);
  font-size: 12px;
}
</style>