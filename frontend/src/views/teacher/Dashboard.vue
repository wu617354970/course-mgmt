<template>
  <div class="page fd-page">
    <PageHeader title="我的首页" :subtitle="`今天 ${todayText} · 从点名开始`">
      <el-button type="primary" :icon="EditPen" @click="$router.push('/teacher/lessons')">我的课表</el-button>
    </PageHeader>

    <div class="grid-cards">
      <StatCard label="今日我的课次" :value="d.todayLessons" unit="节" :icon="Calendar" tone="brand" hint="今天要上" />
      <StatCard label="本周我的课次" :value="d.weekLessons" unit="节" :icon="DataLine" tone="teal" />
      <StatCard
        label="待我审批请假"
        :value="d.pendingLeaves"
        unit="条"
        :icon="Tickets"
        :tone="(d.pendingLeaves || 0) > 0 ? 'warn' : 'neutral'"
        :hint="(d.pendingLeaves || 0) > 0 ? '需要处理' : '暂无待办'"
        clickable
        @click="$router.push('/teacher/leaves')"
      />
      <StatCard label="本班学员" :value="d.studentCount" unit="人" :icon="UserFilled" tone="brand" clickable @click="$router.push('/teacher/students')" />
    </div>

    <el-card>
      <template #header>
        <div class="row-between">
          <span>我今天的课次</span>
          <span class="hint">点「去点名」进入名单</span>
        </div>
      </template>

      <template v-if="todayLessons.length">
        <el-table :data="todayLessons">
          <el-table-column label="时间" width="140">
            <template #default="{ row }"><span class="num">{{ hm(row.startTime) }}–{{ hm(row.endTime) }}</span></template>
          </el-table-column>
          <el-table-column prop="clazzName" label="班级" min-width="150" />
          <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
          <el-table-column label="点名进度" width="120">
            <template #default="{ row }">
              <span class="num">{{ row.markedCount }}/{{ row.rosterCount }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }"><StatusTag kind="lesson" :code="row.status" /></template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button link type="primary" :icon="Checked" @click="$router.push(`/teacher/lessons/${row.id}/attend`)">去点名</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <EmptyState v-else :icon="Calendar" title="今天没有课" desc="课表在「我的课表」里，看看本周剩下的安排。" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Calendar, Checked, DataLine, EditPen, Tickets, UserFilled } from '@element-plus/icons-vue'
import { lessonApi, statsApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'

const d = ref<any>({})
const todayLessons = ref<any[]>([])
const todayText = new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' })

const hm = (t: any) => (t ? String(t).slice(0, 5) : '')

function today() {
  const t = new Date()
  const p = (n: number) => (n < 10 ? '0' + n : '' + n)
  return `${t.getFullYear()}-${p(t.getMonth() + 1)}-${p(t.getDate())}`
}
onMounted(async () => {
  d.value = await statsApi.overview()
  const res: any = await lessonApi.list({ from: today(), to: today(), offset: 0, limit: 50 })
  todayLessons.value = res.data
})
</script>

<style scoped>
.hint {
  font-size: var(--fs-xs);
  color: var(--text-3);
  font-weight: var(--fw-regular);
}
</style>
