<template>
  <div class="stat" :class="[`tone-${tone}`, { clickable }]">
    <div class="left">
      <div class="icon-box">
        <el-icon :size="18"><component :is="icon" /></el-icon>
      </div>
    </div>
    <div class="right">
      <div class="label">{{ label }}</div>
      <div class="value-line">
        <span class="value num">{{ display }}</span>
        <span v-if="unit" class="unit">{{ unit }}</span>
        <span v-if="trend !== null && trend !== undefined" class="trend" :class="trendClass">
          {{ trend > 0 ? '+' : '' }}{{ trend }}%
        </span>
      </div>
      <div v-if="hint" class="hint">{{ hint }}</div>
    </div>
    <MiniSpark v-if="spark && spark.length > 1" class="spark" :data="spark" :color="sparkColor" />
  </div>
</template>

<script setup lang="ts">
/**
 * 指标卡：图标 + 标签 + 大数字 + 单位 + 可选趋势/迷你折线
 * 取代原先「灰标签 + 黑数字」的六连方框。
 */
import { computed, type Component } from 'vue'
import MiniSpark from './MiniSpark.vue'

const props = withDefaults(
  defineProps<{
    label: string
    value: number | string | null | undefined
    unit?: string
    icon?: Component
    tone?: 'brand' | 'ok' | 'warn' | 'danger' | 'teal' | 'neutral'
    hint?: string
    trend?: number | null
    spark?: number[]
    clickable?: boolean
    decimals?: number
  }>(),
  {
    tone: 'brand',
    trend: null,
    clickable: false,
    decimals: 0,
    icon: undefined,
    unit: '',
    hint: '',
    spark: undefined
  }
)

const display = computed(() => {
  const v = props.value
  if (v === null || v === undefined || v === '') return '-'
  const n = typeof v === 'number' ? v : Number(v)
  if (Number.isNaN(n)) return v as string
  return props.decimals > 0 ? n.toFixed(props.decimals) : String(Math.round(n * 100) / 100)
})

const trendClass = computed(() => (Number(props.trend) >= 0 ? 'up' : 'down'))

const sparkColor = computed(() => {
  const map: Record<string, string> = {
    brand: 'var(--brand-500)',
    ok: 'var(--ok-500)',
    warn: 'var(--warn-500)',
    danger: 'var(--danger-500)',
    teal: 'var(--teal-500)',
    neutral: 'var(--ink-400)'
  }
  return map[props.tone] || 'var(--brand-500)'
})
</script>

<style scoped>
.stat {
  position: relative;
  display: flex;
  gap: var(--sp-3);
  align-items: flex-start;
  background: var(--white);
  border: 1px solid var(--border-2);
  border-radius: var(--r-lg);
  padding: var(--sp-4);
  box-shadow: var(--sh-sm);
  transition: box-shadow var(--dur) var(--ease), transform var(--dur) var(--ease);
}
.stat.clickable {
  cursor: pointer;
}
.stat.clickable:hover {
  box-shadow: var(--sh-md);
  transform: translateY(-1px);
}
.icon-box {
  width: 36px;
  height: 36px;
  border-radius: var(--r-md);
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
}
.right {
  min-width: 0;
  flex: 1;
}
.label {
  font-size: var(--fs-sm);
  color: var(--text-3);
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.value-line {
  display: flex;
  align-items: baseline;
  gap: 4px;
}
.value {
  font-size: var(--fs-2xl);
  font-weight: var(--fw-semibold);
  color: var(--text-1);
  line-height: 1.1;
  letter-spacing: -0.01em;
}
.unit {
  font-size: var(--fs-xs);
  color: var(--text-3);
}
.trend {
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
  padding: 1px 6px;
  border-radius: var(--r-full);
  margin-left: 2px;
}
.trend.up {
  color: var(--ok-500);
  background: var(--ok-50);
}
.trend.down {
  color: var(--danger-500);
  background: var(--danger-50);
}
.hint {
  margin-top: 4px;
  font-size: var(--fs-xs);
  color: var(--text-muted);
}
.spark {
  position: absolute;
  right: var(--sp-3);
  bottom: var(--sp-3);
  width: 64px;
  height: 24px;
  opacity: 0.9;
}

/* 语义色：只作用在图标底色与数字色上 */
.tone-brand .icon-box {
  background: var(--brand-50);
  color: var(--brand-500);
}
.tone-ok .icon-box {
  background: var(--ok-50);
  color: var(--ok-500);
}
.tone-warn .icon-box {
  background: var(--warn-50);
  color: var(--warn-500);
}
.tone-danger .icon-box {
  background: var(--danger-50);
  color: var(--danger-500);
}
.tone-teal .icon-box {
  background: var(--teal-50);
  color: var(--teal-500);
}
.tone-neutral .icon-box {
  background: var(--ink-100);
  color: var(--ink-500);
}

.tone-warn .value {
  color: var(--warn-500);
}
.tone-danger .value {
  color: var(--danger-500);
}
.tone-ok .value {
  color: var(--ok-500);
}
.tone-teal .value {
  color: var(--teal-500);
}
</style>
