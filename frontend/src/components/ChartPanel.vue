<template>
  <div ref="el" class="chart-panel" :style="{ height: typeof height === 'number' ? height + 'px' : height }"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: [String, Number], default: 300 },
})

const el = ref(null)
let chart = null
let ro = null

function hasSize() {
  return el.value && el.value.clientWidth > 0 && el.value.clientHeight > 0
}

function render() {
  if (!el.value) return
  // 容器处于隐藏 Tab / 尚未布局时先跳过，等 ResizeObserver 检测到尺寸后再初始化，避免 ECharts 0 宽告警
  if (!hasSize()) return
  if (!chart) chart = echarts.init(el.value)
  chart.setOption(props.option, true)
  chart.resize()
}

onMounted(async () => {
  await nextTick()
  render()
  ro = new ResizeObserver(() => {
    if (!el.value) return
    if (!chart) { if (hasSize()) render() } else chart.resize()
  })
  ro.observe(el.value)
})

watch(() => props.option, () => render(), { deep: true })

onBeforeUnmount(() => {
  ro && ro.disconnect()
  chart && chart.dispose()
  chart = null
})
</script>

<style scoped>
.chart-panel { width: 100%; }
</style>