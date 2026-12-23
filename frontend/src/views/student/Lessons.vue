<template>
  <div class="page fd-page">
  <PageHeader title="我的课表" subtitle="只显示我所在班级的课次" />

  <el-card>
    <template #header>
      <div class="bar">
        <div>
          <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" style="margin-right: 8px" />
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
      <el-table-column label="老师" min-width="160">
        <template #default="{ row }">{{ teacherLabel(row.teacherName, row.teacherCompany) }}</template>
      </el-table-column>
      <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
      <el-table-column prop="deductHours" label="扣课时" width="90" />
      <el-table-column label="状态" width="140">
        <template #default="{ row }">
          <el-tag :type="lessonStatusTagType(row.status)">{{ lessonStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '../../components/PageHeader.vue'
// 时间显示统一成 HH:mm（去掉秒、避免表格里折行）
const hm = (t: any) => (t ? String(t).slice(0, 5) : '')
import { onMounted, ref } from 'vue'
import { lessonApi } from '../../api'
import { lessonStatusLabel, lessonStatusTagType } from '../../utils/labels'
import { teacherLabel } from '../../utils/teacher'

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
