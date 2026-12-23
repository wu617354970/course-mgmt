<template>
  <div class="page-header fd-page-header">
    <div class="main">
      <nav v-if="crumbs.length" class="crumbs">
        <span v-for="(c, i) in crumbs" :key="i">
          <span :class="{ last: i === crumbs.length - 1 }">{{ c }}</span>
          <span v-if="i < crumbs.length - 1" class="sep">/</span>
        </span>
      </nav>
      <div class="title-row">
        <h1 class="title">{{ title }}</h1>
        <slot name="badge" />
      </div>
      <p v-if="subtitle" class="subtitle">{{ subtitle }}</p>
    </div>
    <div class="actions">
      <slot />
    </div>
  </div>
</template>

<script setup lang="ts">
/**
 * 页头：面包屑 + 标题 + 副标题 + 右侧操作区
 * 解决原来「顶栏写页面名、卡片标题又写一遍」的重复。
 */
withDefaults(
  defineProps<{
    title: string
    subtitle?: string
    crumbs?: string[]
  }>(),
  { subtitle: '', crumbs: () => [] }
)
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--sp-4);
  margin-bottom: 0;
  flex-wrap: wrap;
}
.crumbs {
  font-size: var(--fs-xs);
  color: var(--text-3);
  margin-bottom: 6px;
}
.crumbs .sep {
  margin: 0 6px;
  color: var(--ink-300);
}
.crumbs .last {
  color: var(--text-2);
}
.title-row {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}
.title {
  margin: 0;
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
  color: var(--text-1);
  letter-spacing: -0.01em;
}
.subtitle {
  margin: 6px 0 0;
  font-size: var(--fs-sm);
  color: var(--text-3);
}
.actions {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-wrap: wrap;
}
</style>
