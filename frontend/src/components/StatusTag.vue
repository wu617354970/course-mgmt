<template>
  <span class="pill" :class="`t-${tone}`">
    <i class="dot" aria-hidden="true" />
    {{ text }}
  </span>
</template>

<script setup lang="ts">
/**
 * 状态标签：全站唯一的「状态 → 语义色」映射表。
 * 颜色 + 前置圆点双编码，色弱用户也能靠形状/位置区分。
 *
 * kind: lesson 课次 / leave 请假 / attend 考勤 / entity 启用停用 / ledger 流水 / hours 课时余额
 */
import { computed } from 'vue'
import {
  attendStatusLabel,
  entityStatusLabel,
  leaveStatusLabel,
  ledgerTypeLabel,
  lessonStatusLabel
} from '../utils/labels'

type Tone = 'ok' | 'warn' | 'danger' | 'brand' | 'neutral' | 'teal'

const props = defineProps<{
  kind: 'lesson' | 'leave' | 'attend' | 'entity' | 'ledger' | 'hours'
  code?: string | null
  hours?: number | null
  /** 课时不足阈值，默认取 4（与后端 app.low-hours-threshold 一致） */
  threshold?: number
}>()

const LOW = computed(() => props.threshold ?? 4)

const text = computed(() => {
  if (props.kind === 'hours') {
    const v = props.hours
    if (v === null || v === undefined) return '未充值'
    return `${v} 课时`
  }
  switch (props.kind) {
    case 'lesson':
      return lessonStatusLabel(props.code)
    case 'leave':
      return leaveStatusLabel(props.code)
    case 'attend':
      return attendStatusLabel(props.code)
    case 'entity':
      return entityStatusLabel(props.code)
    case 'ledger':
      return ledgerTypeLabel(props.code)
    default:
      return props.code || '-'
  }
})

const tone = computed<Tone>(() => {
  if (props.kind === 'hours') {
    const v = Number(props.hours)
    if (props.hours === null || props.hours === undefined) return 'neutral'
    if (v < 0) return 'danger'
    if (v < LOW.value) return 'warn'
    return 'ok'
  }
  const c = props.code
  switch (props.kind) {
    case 'lesson':
      return c === 'DONE' ? 'ok' : c === 'CANCELLED' ? 'neutral' : 'brand'
    case 'leave':
      return c === 'APPROVED' ? 'ok' : c === 'REJECTED' ? 'danger' : 'warn'
    case 'attend':
      return c === 'PRESENT' ? 'ok' : c === 'ABSENT' ? 'danger' : c === 'LEAVE' ? 'warn' : 'neutral'
    case 'entity':
      return c === 'ACTIVE' ? 'ok' : 'neutral'
    case 'ledger':
      if (c === 'TOP_UP') return 'ok'
      if (c === 'CONSUME') return 'brand'
      if (c === 'REVERSAL' || c === 'REFUND') return 'warn'
      return 'neutral'
    default:
      return 'neutral'
  }
})
</script>

<style scoped>
.pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
  line-height: 20px;
  padding: 0 9px;
  border-radius: var(--r-full);
  white-space: nowrap;
}
.dot {
  width: 5px;
  height: 5px;
  border-radius: var(--r-full);
  background: currentColor;
  flex: 0 0 auto;
}
.t-ok {
  color: var(--ok-500);
  background: var(--ok-50);
}
.t-warn {
  color: var(--warn-500);
  background: var(--warn-50);
}
.t-danger {
  color: var(--danger-500);
  background: var(--danger-50);
}
.t-brand {
  color: var(--brand-600);
  background: var(--brand-50);
}
.t-neutral {
  color: var(--ink-500);
  background: var(--ink-100);
}
.t-teal {
  color: var(--teal-500);
  background: var(--teal-50);
}
</style>
