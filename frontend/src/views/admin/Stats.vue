<template>
  <div class="page fd-page">
    <PageHeader title="统计看板" subtitle="到课与课消的口径都排除已取消课次；净消耗 = 消耗 + 冲正">
      <el-button :icon="Download" @click="noop">导出</el-button>
    </PageHeader>

    <div class="grid-cards">
      <StatCard label="在册学员" :value="d.studentCount" unit="人" :icon="UserFilled" tone="brand" />
      <StatCard label="在册老师" :value="d.teacherCount" unit="人" :icon="Avatar" tone="teal" />
      <StatCard label="班级数" :value="d.classCount" unit="个" :icon="OfficeBuilding" tone="brand" />
      <StatCard label="累计净消耗" :value="d.netConsumeTotal" unit="课时" :icon="TrendCharts" tone="neutral" />
    </div>

    <div class="charts">
      <el-card>
        <template #header>
          <div class="row-between">
            <span>最近 7 天每日课消</span>
            <span class="hint">单位：课时</span>
          </div>
        </template>
        <BarChart v-if="daily.length" :data="daily" :height="180" unit="课时" />
        <EmptyState v-else title="近 7 天还没有课消记录" desc="点名或手工课消后，这里会出现每天的消耗柱状图。" />
      </el-card>

      <el-card>
        <template #header>
          <div class="row-between">
            <span>班级到课率</span>
            <span class="hint">分母不含请假</span>
          </div>
        </template>

        <template v-if="classRate.length">
          <div v-for="c in classRate" :key="c.clazzName" class="rate-row">
            <div class="rate-head">
              <span class="cname">{{ c.clazzName }}{{ c.teacherCompany ? ' · ' + c.teacherCompany : '' }}</span>
              <span class="rate-val num" :class="rateTone(c.attendRate)">{{ c.attendRate == null ? '—' : c.attendRate + '%' }}</span>
            </div>
            <div class="track">
              <div class="fill" :class="rateTone(c.attendRate)" :style="{ width: (c.attendRate || 0) + '%' }" />
            </div>
            <div class="rate-meta">
              <span>到课 {{ c.present }}</span>
              <span>缺勤 {{ c.absent }}</span>
              <span>请假 {{ c.leaveCount }}</span>
              <span>请假率 {{ c.leaveRate == null ? '—' : c.leaveRate + '%' }}</span>
            </div>
          </div>
        </template>
        <EmptyState v-else title="还没有考勤数据" desc="点名之后，各班的到课率会出现在这里。" />
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Avatar, Download, OfficeBuilding, TrendCharts, UserFilled } from '@element-plus/icons-vue'
import { statsApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import PageHeader from '../../components/PageHeader.vue'
import BarChart from '../../components/BarChart.vue'
import EmptyState from '../../components/EmptyState.vue'

const d = ref<any>({})
const daily = computed(() => (d.value.dailyConsume || []).map((x: any) => ({ label: x.d, value: Number(x.hours) || 0 })))
const classRate = computed(() => d.value.classAttendRate || [])

function rateTone(r: number | null) {
  if (r == null) return 'neutral'
  if (r >= 90) return 'ok'
  if (r >= 70) return 'warn'
  return 'danger'
}
function noop() {
  ElMessage.info('导出功能待接入，可先用浏览器打印为 PDF')
}

onMounted(async () => {
  d.value = await statsApi.overview()
})
</script>

<style scoped>
.charts {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--sp-4);
  margin-top: 0;
}
.hint {
  font-size: var(--fs-xs);
  color: var(--text-3);
  font-weight: var(--fw-regular);
}
.rate-row {
  padding: var(--sp-3) 0;
  border-bottom: 1px dashed var(--border-2);
}
.rate-row:last-child {
  border-bottom: none;
}
.rate-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 6px;
}
.cname {
  font-size: var(--fs-base);
  color: var(--text-1);
  font-weight: var(--fw-medium);
}
.rate-val {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
}
.track {
  height: 8px;
  border-radius: var(--r-full);
  background: var(--ink-100);
  overflow: hidden;
}
.fill {
  height: 100%;
  border-radius: var(--r-full);
  transition: width 600ms var(--ease);
}
.fill.ok {
  background: var(--ok-500);
}
.fill.warn {
  background: var(--warn-500);
}
.fill.danger {
  background: var(--danger-500);
}
.fill.neutral {
  background: var(--ink-300);
}
.rate-val.ok {
  color: var(--ok-500);
}
.rate-val.warn {
  color: var(--warn-500);
}
.rate-val.danger {
  color: var(--danger-500);
}
.rate-val.neutral {
  color: var(--text-3);
}
.rate-meta {
  margin-top: 6px;
  display: flex;
  gap: var(--sp-4);
  font-size: var(--fs-xs);
  color: var(--text-3);
}
@media (max-width: 1100px) {
  .charts {
    grid-template-columns: 1fr;
  }
}
</style>
