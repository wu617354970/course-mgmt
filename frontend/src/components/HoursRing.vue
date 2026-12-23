<template>
  <div class="ring">
    <svg :width="size" :height="size" :viewBox="`0 0 ${size} ${size}`">
      <circle :cx="c" :cy="c" :r="r" fill="none" :stroke="trackColor" :stroke-width="stroke" />
      <circle
        :cx="c"
        :cy="c"
        :r="r"
        fill="none"
        :stroke="color"
        :stroke-width="stroke"
        stroke-linecap="round"
        :stroke-dasharray="dash"
        :transform="`rotate(-90 ${c} ${c})`"
        class="bar"
      />
    </svg>
    <div class="center">
      <div class="value num">{{ valueText }}</div>
      <div class="label">{{ label }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
/**
 * 环形进度：课时余额可视化（家长端/详情页）。
 * 零依赖 SVG，进度变化有过渡动画。
 */
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    value: number
    total: number
    label?: string
    size?: number
    stroke?: number
    tone?: 'teal' | 'brand' | 'ok' | 'warn' | 'danger'
  }>(),
  { label: '剩余课时', size: 116, stroke: 10, tone: 'teal' }
)

const c = computed(() => props.size / 2)
const r = computed(() => props.size / 2 - props.stroke / 2)
const circ = computed(() => 2 * Math.PI * r.value)
const ratio = computed(() => {
  if (!props.total || props.total <= 0) return 0
  return Math.max(0, Math.min(1, props.value / props.total))
})
const dash = computed(() => {
  const len = circ.value * ratio.value
  return `${len} ${circ.value - len}`
})
const valueText = computed(() => {
  const v = Number(props.value)
  return Number.isNaN(v) ? '-' : String(Math.round(v * 100) / 100)
})

const color = computed(() => {
  const map: Record<string, string> = {
    teal: 'var(--teal-400)',
    brand: 'var(--brand-500)',
    ok: 'var(--ok-500)',
    warn: 'var(--warn-500)',
    danger: 'var(--danger-500)'
  }
  const v = Number(props.value)
  if (v < 0) return 'var(--danger-500)'
  if (props.total && v < props.total * 0.25) return 'var(--warn-500)'
  return map[props.tone] || 'var(--teal-400)'
})
const trackColor = 'var(--ink-100)'
</script>

<style scoped>
.ring {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.bar {
  transition: stroke-dasharray 600ms var(--ease);
}
.center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
}
.value {
  font-size: var(--fs-2xl);
  font-weight: var(--fw-semibold);
  color: var(--text-1);
  line-height: 1;
}
.label {
  font-size: var(--fs-xs);
  color: var(--text-3);
}
</style>
