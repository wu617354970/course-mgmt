<template>
  <div class="page fd-page">
  <PageHeader title="请假审批" subtitle="本班学员的请假，通过即标为请假且不扣课时" />

  <el-card>
    <template #header>
      <div class="bar">
        <div>
          <el-select v-model="status" placeholder="状态" clearable style="width: 140px; margin-right: 8px">
            <el-option v-for="opt in LEAVE_STATUS_OPTIONS" :key="opt.value"
                       :label="opt.label" :value="opt.value" />
          </el-select>
          <el-button @click="load">查询</el-button>
        </div>
      </div>
    </template>
    <el-table :data="rows" empty-text="暂无数据">
      <el-table-column prop="studentName" label="学员" width="120" />
      <el-table-column prop="clazzName" label="班级" width="120" />
      <el-table-column prop="teacherCompany" label="所属公司" width="120" />
      <el-table-column label="范围" width="240">
        <template #default="{ row }">
          {{ row.startDate }} ~ {{ row.endDate }}
          <el-tag v-if="row.lessonId" size="small" style="margin-left: 6px">课次#{{ row.lessonId }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="事由" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="leaveStatusTagType(row.status)">
            {{ leaveStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING'">
            <el-button link type="success" @click="act(row, 'approve')">通过</el-button>
            <el-button link type="danger" @click="act(row, 'reject')">驳回</el-button>
          </template>
          <span v-else style="color: var(--text-3); font-size: 12px">已处理</span>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '../../components/PageHeader.vue'
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { leaveApi } from '../../api'
import {
  LEAVE_STATUS_OPTIONS,
  leaveStatusLabel,
  leaveStatusTagType
} from '../../utils/labels'

const rows = ref<any[]>([])
const status = ref('PENDING')

async function load() {
  const params: any = { offset: 0, limit: 200 }
  if (status.value) params.status = status.value
  rows.value = ((await leaveApi.list(params)) as any).data
}
async function act(row: any, type: 'approve' | 'reject') {
  const { value } = await ElMessageBox.prompt('审批意见（可留空）', '请假审批', { inputValue: '' })
  if (type === 'approve') await leaveApi.approve(row.id, { remark: value })
  else await leaveApi.reject(row.id, { remark: value })
  ElMessage.success('已处理')
  load()
}
onMounted(load)
</script>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
</style>
