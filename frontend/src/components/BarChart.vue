<template>
  <div class="chart">
    <div class="plot" :style="{ height: height + 'px' }">
      <div v-for="(d, i) in data" :key="i" class="col" :title="`${d.label}：${d.value} ${unit}`">
        <div class="col-inner">
          <span class="v num">{{ d.value }}</span>
          <div class="bar" :style="{ height: barHeight(d.value) + '%', background: color }" />
        </div>
        <div class="x">{{ shortLabel(d.label) }}</div>
      </div>
      <div v-if="!data.length" class="none">暂无数据</div>
    </div>
  </div>
</template>

<script setup lang="ts">
/**
 * 柱状图：零依赖（纯 CSS 高度），用于「最近 7 天每日课消」「班级到课率」等小图表。
 * 数据量小、无交互需求时比引入 echarts 更划算。
 */
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    data: { label: string; value: number }[]
    height?: number
    unit?: string
    color?: string
  }>(),
  { height: 140, unit: '', color: 'var(--brand-500)' }
)

const max = computed(() => {
  const m = Math.max(...props.data.map((d) => Number(d.value) || 0), 0)
  return m || 1
})

function barHeight(v: number) {
  const val = Number(v) || 0
  return Math.max((val / max.value) * 100, val > 0 ? 4 : 0)
}

function shortLabel(l: string) {
  // 2026-11-06 → 11-06
  return l && l.length >= 10 ? l.slice(5) : l
}
</script>

<style scoped>
.chart {
  width: 100%;
}
.plot {
  display: flex;
  align-items: flex-end;
  gap: var(--sp-2);
  padding-top: var(--sp-4);
  position: relative;
}
.col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  height: 100%;
}
.col-inner {
  flex: 1;
  width: 100%;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  align-items: center;
  gap: 4px;
}
.v {
  font-size: var(--fs-xs);
  color: var(--text-3);
  opacity: 0;
  transition: opacity var(--dur) var(--ease);
}
.col:hover .v {
  opacity: 1;
}
.bar {
  width: 100%;
  max-width: 46px;
  border-radius: var(--r-sm) var(--r-sm) 2px 2px;
  transition: height 500ms var(--ease), filter var(--dur) var(--ease);
  min-height: 0;
}
.col:hover .bar {
  filter: brightness(1.08);
}
.x {
  margin-top: 8px;
  font-size: var(--fs-xs);
  color: var(--text-3);
  white-space: nowrap;
}
.none {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-3);
  font-size: var(--fs-sm);
}
</style>
