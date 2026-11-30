<template>
  <article class="stall-card" @click="$emit('open', stall)">
    <div class="stall-card-head">
      <div class="stall-avatar">{{ (stall.name || '摊').slice(0, 1) }}</div>
      <div class="grow">
        <div class="stall-name ellipsis">{{ stall.name }}</div>
        <div class="tiny muted ellipsis">{{ stall.marketName || '星港夜市' }} · {{ stall.code }}</div>
      </div>
      <span class="badge" :class="stall.openToday ? 'badge-green' : ''">
        {{ stall.openToday ? '今日出摊' : '今日休息' }}
      </span>
    </div>
    <p class="stall-desc clamp-2">{{ stall.intro || '摊位主理人正在准备今日的限定菜单。' }}</p>
    <div class="stall-foot">
      <span class="ellipsis">{{ stall.category || '夜市摊位' }} · 信用 {{ stall.creditScore ?? 100 }}</span>
      <span class="badge badge-wine">去看看</span>
    </div>
  </article>
</template>

<script setup>
defineProps({ stall: { type: Object, required: true } })
defineEmits(['open'])
</script>