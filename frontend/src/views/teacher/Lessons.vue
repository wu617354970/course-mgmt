<template>
  <div class="page fd-page">
    <PageHeader title="我的课表" subtitle="只显示我授课的课次" />

    <el-card>
    <template #header>
      <div class="bar">
        <div>
          <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" />
          <el-button @click="load">查询</el-button>
        </div>
      </div>
    </template>
    <el-table :data="rows" empty-text="暂无数据">
      <el-table-column prop="lessonDate" label="日期" width="120" />
      <el-table-column label="时间" width="150">
        <template #default="{ row }">{{ hm(row.startTime) }}–{{ hm(row.endTime) }}</template>
      </el-table-column>
      <el-table-column prop="clazzName" label="班级" />
      <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
      <el-table-column prop="deductHours" label="扣课时" width="90" />
      <el-table-column label="进度" width="100">
        <template #default="{ row }">{{ row.markedCount }}/{{ row.rosterCount }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="lessonStatusTagType(row.status)">{{ lessonStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" :disabled="row.status === 'CANCELLED'"
                     @click="$router.push(`/teacher/lessons/${row.id}/attend`)">点名</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
  </div>
</template>

<script setup lang="ts">
// 时间显示统一成 HH:mm（去掉秒、避免表格里折行）
const hm = (t: any) => (t ? String(t).slice(0, 5) : '')
import { onMounted, ref } from 'vue'
import { lessonApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import { lessonStatusLabel, lessonStatusTagType } from '../../utils/labels'

const rows = ref<any[]>([])
const range = ref<any>(null)

async function load() {
  const params: any = { offset: 0, limit: 200 }
  if (range.value) {
    params.from = range.value[0]
    params.to = range.value[1]
  }
  rows.value = ((await lessonApi.my(params)) as any).data
}
onMounted(load)
</script>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
</style>
