<template>
  <div ref="el" class="trend-chart" :style="{ height }"></div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  labels: { type: Array, default: () => [] },
  values: { type: Array, default: () => [] },
  height: { type: String, default: '220px' },
  color: { type: String, default: '#7c1f2d' },
  area: { type: Boolean, default: true }
})

const el = ref(null)
let chart = null
let observer = null

function render() {
  if (!el.value) return
  if (!chart) chart = echarts.init(el.value)
  chart.setOption({
    grid: { left: 8, right: 12, top: 18, bottom: 8, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#111',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 11 }
    },
    xAxis: {
      type: 'category',
      data: props.labels,
      axisLine: { lineStyle: { color: '#d7cbb9' } },
      axisTick: { show: false },
      axisLabel: { color: '#8b8377', fontSize: 10 }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#e7e1d6' } },
      axisLabel: { color: '#8b8377', fontSize: 10 },
      axisLine: { show: false }
    },
    series: [{
      type: 'line',
      data: props.values,
      smooth: 0.35,
      symbol: 'circle',
      symbolSize: 5,
      lineStyle: { width: 1.5, color: props.color },
      itemStyle: { color: props.color },
      areaStyle: props.area
        ? {
            color: {
              type: 'linear',
              x: 0, y: 0, x2: 0, y2: 1,
              colorStops: [
                { offset: 0, color: 'rgba(124,31,45,0.18)' },
                { offset: 1, color: 'rgba(124,31,45,0.01)' }
              ]
            }
          }
        : undefined
    }]
  })
}

function resize() {
  chart?.resize()
}

onMounted(() => {
  render()
  observer = new ResizeObserver(resize)
  observer.observe(el.value)
})

watch(() => [props.labels, props.values], render, { deep: true })

onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
})
</script>

<style scoped>
.trend-chart {
  width: 100%;
  min-height: 160px;
}
</style>