<template>
  <div class="page fd-page">
  <PageHeader title="代点名" subtitle="管理员可对任意课次代点名" />

  <el-card>
    <template #header>
      <div class="bar">
        <div>
          <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" style="margin-right: 8px" />
          <el-button @click="load">查询课次</el-button>
        </div>
      </div>
    </template>

    <el-table :data="rows" empty-text="暂无数据">
      <el-table-column prop="lessonDate" label="日期" width="120" />
      <el-table-column label="时间" width="140">
        <template #default="{ row }">{{ hm(row.startTime) }}–{{ hm(row.endTime) }}</template>
      </el-table-column>
      <el-table-column prop="clazzName" label="班级" />
      <el-table-column label="老师" min-width="160">
        <template #default="{ row }">{{ teacherLabel(row.teacherName, row.teacherCompany) }}</template>
      </el-table-column>
      <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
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
          <el-button link type="primary" :disabled="row.status === 'CANCELLED'" @click="openMark(row)">点名</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="markVisible" :title="`点名 - ${current?.clazzName || ''} ${current?.teacherCompany || ''} ${current?.lessonDate || ''}`" width="720px">
      <el-alert v-if="warnings.length" type="warning" :closable="false" style="margin-bottom: 12px">
        <div v-for="w in warnings" :key="w.studentId">学员 {{ w.studentId }}：{{ w.message }}</div>
      </el-alert>
      <el-table :data="roster" empty-text="暂无数据">
        <el-table-column prop="studentId" label="ID" width="70" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column label="剩余课时" width="120">
          <template #default="{ row }">
            <el-tag :type="row.lowHours ? 'danger' : 'success'">{{ row.remainHours }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="请假" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.leaveStatus" type="warning">已批准</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="考勤">
          <template #default="{ row }">
            <!-- 已请假学员只展示状态；管理员改到课走单独确认，避免误扣 -->
            <div v-if="row._status === 'LEAVE'" class="leave-lock">
              <el-tag type="warning">请假</el-tag>
              <el-button link type="primary" @click="row._status = 'PRESENT'">改为到课</el-button>
            </div>
            <el-radio-group v-else v-model="row._status">
              <el-radio label="PRESENT">到课</el-radio>
              <el-radio label="ABSENT">缺勤</el-radio>
            </el-radio-group>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="markVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">提交点名</el-button>
      </template>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '../../components/PageHeader.vue'
// 时间显示统一成 HH:mm（去掉秒、避免表格里折行）
const hm = (t: any) => (t ? String(t).slice(0, 5) : '')
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { lessonApi } from '../../api'
import { lessonStatusLabel, lessonStatusTagType } from '../../utils/labels'
import { teacherLabel } from '../../utils/teacher'

const rows = ref<any[]>([])
const roster = ref<any[]>([])
const warnings = ref<any[]>([])
const markVisible = ref(false)
const current = ref<any>(null)
const range = ref<any>(null)

async function load() {
  const params: any = { offset: 0, limit: 200 }
  if (range.value) {
    params.from = range.value[0]
    params.to = range.value[1]
  }
  rows.value = ((await lessonApi.list(params)) as any).data
}
async function openMark(row: any) {
  current.value = row
  warnings.value = []
  const data: any = await lessonApi.roster(row.id)
  roster.value = data.map((r: any) => ({
    ...r,
    _status: r.attendanceStatus === 'LEAVE' || r.leaveStatus ? 'LEAVE' : (r.attendanceStatus || 'PRESENT')
  }))
  markVisible.value = true
}
async function submit() {
  const items = roster.value.map((r) => ({ studentId: r.studentId, status: r._status }))
  const res: any = await lessonApi.attendance(current.value.id, { items })
  warnings.value = res.warning || []
  if (warnings.value.length) {
    ElMessage.warning('点名成功，存在余额不足警告')
  } else {
    ElMessage.success('点名成功')
    markVisible.value = false
  }
  load()
}
onMounted(load)
</script>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
.leave-lock { display: flex; align-items: center; gap: 8px; }
</style>
