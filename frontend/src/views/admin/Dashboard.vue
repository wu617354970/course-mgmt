<template>
  <div class="page fd-page">
    <PageHeader
      title="首页看板"
      :subtitle="`今天 ${today} · 一眼看清待办与风险`"
    >
      <el-button :icon="Calendar" @click="$router.push('/admin/lessons')">去排课</el-button>
      <el-button type="primary" :icon="Checked" @click="$router.push('/admin/attendance')">去点名</el-button>
    </PageHeader>

    <div class="grid-cards">
      <StatCard label="今日课次" :value="d.todayLessons" unit="节" :icon="Calendar" tone="brand" hint="今天要上的课" clickable @click="$router.push('/admin/lessons')" />
      <StatCard label="本周课次" :value="d.weekLessons" unit="节" :icon="DataLine" tone="teal" hint="本周排课总量" />
      <StatCard
        label="待审批请假"
        :value="d.pendingLeaves"
        unit="条"
        :icon="Tickets"
        :tone="(d.pendingLeaves || 0) > 0 ? 'warn' : 'neutral'"
        :hint="(d.pendingLeaves || 0) > 0 ? '需要处理' : '暂无待办'"
        clickable
        @click="$router.push('/admin/leaves')"
      />
      <StatCard label="在册学员" :value="d.studentCount" unit="人" :icon="UserFilled" tone="brand" clickable @click="$router.push('/admin/students')" />
      <StatCard
        label="课时不足课程包"
        :value="d.lowHoursCount"
        unit="个"
        :icon="Warning"
        :tone="(d.lowHoursCount || 0) > 0 ? 'danger' : 'ok'"
        :hint="`阈值 < ${d.lowHoursThreshold ?? 4} 课时`"
      />
      <StatCard label="累计净消耗" :value="d.netConsumeTotal" unit="课时" :icon="TrendCharts" tone="neutral" hint="冲正后口径" />
    </div>

    <el-card class="low-hours">
      <template #header>
        <div class="row-between">
          <span>课时不足课程包</span>
          <span class="card-hint">按课程包判，阈值 &lt; {{ d.lowHoursThreshold ?? 4 }} 课时 · 一门课一个包，不跨课程相加</span>
        </div>
      </template>

      <template v-if="lowList.length">
        <el-table :data="lowList">
          <el-table-column prop="studentId" label="学员ID" width="90" />
          <el-table-column prop="studentName" label="姓名" width="140" />
          <el-table-column prop="courseTypeName" label="课程" width="160" />
          <el-table-column label="该课程剩余">
            <template #default="{ row }">
              <StatusTag kind="hours" :hours="row.remainHours" :threshold="d.lowHoursThreshold ?? 4" />
            </template>
          </el-table-column>
        </el-table>
      </template>
      <EmptyState
        v-else
        tone="ok"
        :icon="CircleCheck"
        title="没有课时不足的课程包"
        desc="所有在读学员的课时余额都在阈值之上，暂时不用催续费。"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  Calendar,
  Checked,
  CircleCheck,
  DataLine,
  Tickets,
  TrendCharts,
  UserFilled,
  Warning
} from '@element-plus/icons-vue'
import { statsApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'

const d = ref<any>({})
const lowList = computed(() => d.value.lowHoursStudents || [])
const today = new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' })

onMounted(async () => {
  d.value = await statsApi.overview()
})
</script>

<style scoped>
.low-hours {
  margin-top: 0;
}
.card-hint {
  font-size: var(--fs-xs);
  color: var(--text-3);
  font-weight: var(--fw-regular);
}
</style>
