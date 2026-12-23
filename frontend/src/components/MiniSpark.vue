<template>
  <svg class="spark" viewBox="0 0 64 24" preserveAspectRatio="none" aria-hidden="true">
    <defs>
      <linearGradient :id="gid" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" :stop-color="color" stop-opacity="0.28" />
        <stop offset="100%" :stop-color="color" stop-opacity="0" />
      </linearGradient>
    </defs>
    <path :d="areaPath" :fill="`url(#${gid})`" />
    <polyline :points="points" fill="none" :stroke="color" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
    <circle v-if="lastPoint" :cx="lastPoint[0]" :cy="lastPoint[1]" r="1.8" :fill="color" />
  </svg>
</template>

<script setup lang="ts">
/** 迷你折线：零依赖 SVG，用于指标卡右下角趋势 */
import { computed } from 'vue'

const props = withDefaults(defineProps<{ data: number[]; color?: string }>(), {
  color: 'var(--brand-500)'
})

let seq = 0
const gid = `spark-grad-${++seq}-${Math.random().toString(36).slice(2, 7)}`

const norm = computed(() => {
  const d = props.data && props.data.length ? props.data : [0, 0]
  const min = Math.min(...d)
  const max = Math.max(...d)
  const span = max - min || 1
  const stepX = 64 / Math.max(d.length - 1, 1)
  return d.map((v, i) => [i * stepX, 22 - ((v - min) / span) * 20] as [number, number])
})

const points = computed(() => norm.value.map((p) => `${p[0].toFixed(1)},${p[1].toFixed(1)}`).join(' '))
const areaPath = computed(() => {
  const pts = norm.value
  if (!pts.length) return ''
  const line = pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${p[0].toFixed(1)},${p[1].toFixed(1)}`).join(' ')
  return `${line} L64,24 L0,24 Z`
})
const lastPoint = computed(() => norm.value[norm.value.length - 1])
</script>

<style scoped>
.spark {
  display: block;
  overflow: visible;
}
</style>
