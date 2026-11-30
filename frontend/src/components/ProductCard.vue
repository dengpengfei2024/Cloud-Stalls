<template>
  <article class="product-card" @click="$emit('open', product)">
    <MediaCover :src="product.cover" :label="product.name" ratio="4 / 3" />
    <div class="product-body">
      <div class="product-name clamp-2">{{ product.name }}</div>
      <div class="product-meta ellipsis">
        {{ product.stallName || '云上小摊' }}<span v-if="product.unit"> · {{ product.unit }}</span>
      </div>
      <div class="product-foot">
        <div class="row gap-4" style="min-width: 0">
          <span class="price">{{ money(product.price) }}</span>
          <span v-if="product.originPrice" class="price-origin">¥{{ money(product.originPrice) }}</span>
        </div>
        <button class="product-add" type="button" aria-label="加入订单" @click.stop="$emit('add', product)">+</button>
      </div>
    </div>
  </article>
</template>

<script setup>
import MediaCover from './MediaCover.vue'
import { money } from '../api/http'

defineProps({ product: { type: Object, required: true } })
defineEmits(['open', 'add'])
</script>