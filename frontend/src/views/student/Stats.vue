<template>
  <div class="page fd-page">
    <PageHeader title="我的统计" subtitle="到课率分母不含请假；净消耗只统计「消耗」流水" />

    <div class="grid-cards">
      <StatCard label="课程包数" :value="(d.packages || []).length" unit="个" :icon="Collection" tone="teal" hint="按课程分开" />
      <StatCard label="到课 / 缺勤" :value="`${d.presentCount ?? 0} / ${d.absentCount ?? 0}`" unit="" :icon="CircleCheck" tone="ok" />
      <StatCard label="请假次数" :value="d.leaveCount" unit="次" :icon="Tickets" :tone="(d.leaveCount || 0) > 0 ? 'warn' : 'neutral'" />
      <StatCard label="净消耗课时" :value="d.netConsume" unit="课时" :icon="TrendCharts" tone="brand" />
    </div>

    <el-card>
      <template #header>
        <div class="row-between">
          <span>分课程课时包</span>
          <span class="hint">各课程独立计价，不跨课程相加</span>
        </div>
      </template>
      <el-table v-if="(d.packages || []).length" :data="d.packages">
        <el-table-column prop="courseTypeName" label="课程" min-width="130" />
        <el-table-column prop="totalHours" label="累计充值" width="110" align="right" />
        <el-table-column label="剩余" width="120">
          <template #default="{ row }">
            <StatusTag kind="hours" :hours="row.remainHours" :threshold="4" />
          </template>
        </el-table-column>
        <el-table-column label="单价(元/课时)" width="150" align="right">
          <template #default="{ row }"><span class="num">¥{{ Number(row.avgPrice || 0).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column label="剩余折合" width="130" align="right">
          <template #default="{ row }"><span class="num">¥{{ Number(row.remainAmount || 0).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column prop="deductHours" label="每次扣" width="100" align="right" />
      </el-table>
      <EmptyState v-else tone="teal" :icon="Wallet" title="还没有课时包" desc="充值后这里会按课程分别统计。" />
    </el-card>

    <el-card>
      <template #header>出勤概览</template>
      <div class="rates">
        <div class="rate">
          <div class="rate-k">到课率</div>
          <div class="rate-v num text-ok">{{ d.attendRate == null ? '—' : d.attendRate + '%' }}</div>
        </div>
        <div class="rate">
          <div class="rate-k">请假率</div>
          <div class="rate-v num text-warn">{{ d.leaveRate == null ? '—' : d.leaveRate + '%' }}</div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { CircleCheck, Collection, Tickets, TrendCharts, Wallet } from '@element-plus/icons-vue'
import { statsApi } from '../../api'
import { useAuthStore } from '../../stores/auth'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'

const d = ref<any>({})
const auth = useAuthStore()
onMounted(async () => {
  d.value = await statsApi.student(auth.studentId)
})
</script>

<style scoped>
.hint {
  font-size: var(--fs-xs);
  color: var(--text-3);
  font-weight: var(--fw-regular);
}
.rates {
  display: flex;
  gap: var(--sp-10);
}
.rate-k {
  font-size: var(--fs-sm);
  color: var(--text-3);
  margin-bottom: 6px;
}
.rate-v {
  font-size: var(--fs-3xl);
  font-weight: var(--fw-semibold);
  line-height: 1;
}
</style>
