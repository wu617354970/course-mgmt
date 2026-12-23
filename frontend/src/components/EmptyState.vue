<template>
  <div class="empty">
    <div class="art" :class="`tone-${tone}`">
      <el-icon :size="22"><component :is="icon" /></el-icon>
    </div>
    <div class="text">{{ title }}</div>
    <div v-if="desc" class="desc">{{ desc }}</div>
    <div v-if="$slots.default" class="action">
      <slot />
    </div>
  </div>
</template>

<script setup lang="ts">
/**
 * 空态：插画位 + 说明 + 行动按钮
 * 替代只显示一行灰字「暂无数据」。
 */
import { Document } from '@element-plus/icons-vue'
import type { Component } from 'vue'

withDefaults(
  defineProps<{
    title?: string
    desc?: string
    icon?: Component
    tone?: 'brand' | 'neutral' | 'ok' | 'teal'
  }>(),
  { title: '这里还没有数据', desc: '', icon: () => Document, tone: 'brand' }
)
</script>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--sp-8) var(--sp-4);
  text-align: center;
}
.art {
  width: 52px;
  height: 52px;
  border-radius: var(--r-full);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: var(--sp-3);
}
.tone-brand {
  background: var(--brand-50);
  color: var(--brand-500);
}
.tone-neutral {
  background: var(--ink-100);
  color: var(--ink-400);
}
.tone-ok {
  background: var(--ok-50);
  color: var(--ok-500);
}
.tone-teal {
  background: var(--teal-50);
  color: var(--teal-500);
}
.text {
  font-size: var(--fs-base);
  color: var(--text-2);
  font-weight: var(--fw-medium);
}
.desc {
  margin-top: 6px;
  font-size: var(--fs-sm);
  color: var(--text-3);
  max-width: 380px;
  line-height: 1.6;
}
.action {
  margin-top: var(--sp-4);
}
</style>
