<template>
  <div class="media-cover" :style="{ aspectRatio: ratio }">
    <img
      v-if="shouldLoad"
      :src="src"
      :alt="label || 'cover'"
      loading="lazy"
      @error="failed = true"
    />
    <div v-else class="media-fallback">
      <span>{{ fallbackText }}</span>
      <small v-if="label">{{ label }}</small>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { assetUrl } from '../api/http'

const props = defineProps({
  src: { type: String, default: '' },
  label: { type: String, default: '' },
  ratio: { type: String, default: '4 / 3' }
})

const failed = ref(false)
watch(() => props.src, () => { failed.value = false })

// 种子数据里的 img.example.com 是占位图，直接展示本地渐变占位，避免无意义的 DNS 错误
const shouldLoad = computed(() => {
  return Boolean(props.src) && !failed.value && !/img\.example\.com/i.test(props.src)
})

const fallbackText = computed(() => {
  const text = (props.label || '').trim()
  return text ? text.slice(0, 2) : '小摊'
})
</script>

<style scoped>
.media-cover {
  width: 100%;
  overflow: hidden;
  background: linear-gradient(135deg, #efe4d4, #ddcdb8);
  position: relative;
}
.media-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.media-fallback {
  width: 100%;
  height: 100%;
  min-height: 120px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: rgba(94, 22, 33, 0.58);
}
.media-fallback span {
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -0.08em;
}
.media-fallback small {
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  opacity: 0.72;
}
</style>