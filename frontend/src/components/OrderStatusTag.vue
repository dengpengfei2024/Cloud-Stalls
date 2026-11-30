<template>
  <span class="order-status" :class="`status-${status}`">{{ text }}</span>
</template>

<script setup>
import { computed } from 'vue'
import { orderStatusText } from '../api/http'

const props = defineProps({
  status: { type: [Number, String], default: 0 },
  label: { type: String, default: '' }
})
const text = computed(() => props.label || orderStatusText(Number(props.status)))
</script>