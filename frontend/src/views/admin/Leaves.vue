<template>
  <div class="page fd-page">
  <PageHeader title="请假审批" subtitle="管理员可审批全部并改判，改判记操作日志" />

  <el-card>
    <template #header>
      <div class="bar">
        <div>
          <el-select v-model="status" placeholder="状态" clearable style="width: 140px; margin-right: 8px">
            <el-option v-for="opt in LEAVE_STATUS_OPTIONS" :key="opt.value"
                       :label="opt.label" :value="opt.value" />
          </el-select>
          <el-button @click="onSearch">查询</el-button>
        </div>
        <span class="spacer" />
      </div>
    </template>
    <el-table v-loading="loading" :data="rows" empty-text="没有请假单">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="studentName" label="学员" width="110" />
      <el-table-column prop="clazzName" label="班级" width="140" />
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
      <el-table-column prop="reviewRemark" label="审批意见" width="140" />
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button v-if="row.status !== 'APPROVED'" link type="success" @click="act(row, 'approve')">
            {{ row.status === 'PENDING' ? '通过' : '改判通过' }}
          </el-button>
          <el-button v-if="row.status !== 'REJECTED'" link type="danger" @click="act(row, 'reject')">
            {{ row.status === 'PENDING' ? '驳回' : '改判驳回' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="total, sizes, prev, pager, next"
                     :total="page.total" :page-size="page.limit" :page-sizes="[15, 20, 50, 100, 200]"
                     :current-page="Math.floor(page.offset / page.limit) + 1"
                     @current-change="onPageChange" @size-change="onSizeChange" />
    </div>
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
const status = ref('')
const loading = ref(false)

// 默认每页 15 条，方便一屏看完当前页
const page = ref({ offset: 0, limit: 15, total: 0 })

async function load() {
  const params: any = { offset: page.value.offset, limit: page.value.limit }
  if (status.value) params.status = status.value
  loading.value = true
  try {
    const res: any = await leaveApi.list(params)
    rows.value = res.data || []
    page.value.total = res.total || 0
  } finally {
    loading.value = false
  }
}
function onSearch() {
  page.value.offset = 0
  load()
}
function onPageChange(p: number) {
  page.value.offset = (p - 1) * page.value.limit
  load()
}
function onSizeChange(s: number) {
  page.value.limit = s
  page.value.offset = 0
  load()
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
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>
