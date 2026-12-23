<template>
  <div class="page fd-page">
  <PageHeader title="本班学员" subtitle="只读：一个课时包一行，各科课时与单价独立" />

  <el-card>
    <template #header>
      <div class="fd-toolbar bar">
        <div class="fd-toolbar__filters">
          <el-input v-model="q" placeholder="姓名/电话" class="fd-toolbar__search" clearable />
          <el-button @click="load">查询</el-button>
        </div>
      </div>
    </template>
    <el-table :data="rows" border :span-method="spanMethod" empty-text="暂无数据">
      <el-table-column prop="studentId" label="学员ID" width="80" align="center" />
      <el-table-column prop="studentName" label="姓名" width="100" />
      <el-table-column prop="phone" label="电话" width="130" />
      <el-table-column label="课程" min-width="130">
        <template #default="{ row }">
          <el-tag v-if="row.hasPackage" size="small">{{ row.courseTypeName }}</el-tag>
          <span v-else class="hint">未充课时</span>
        </template>
      </el-table-column>
      <el-table-column label="单价(元/课时)" width="120" align="right">
        <template #default="{ row }">
          <span v-if="row.hasPackage">¥{{ Number(row.avgPrice || 0).toFixed(2) }}</span>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <el-table-column label="累计充值课时" width="120" align="right">
        <template #default="{ row }">
          <span v-if="row.hasPackage">{{ row.totalHours }}</span>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <el-table-column label="剩余课时" width="110" align="right">
        <template #default="{ row }">
          <el-tag v-if="row.hasPackage" :type="Number(row.remainHours) < 4 ? 'danger' : 'success'">
            {{ row.remainHours }}
          </el-tag>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <el-table-column label="剩余折合" width="120" align="right">
        <template #default="{ row }">
          <span v-if="row.hasPackage" :class="{ neg: Number(row.remainAmount) < 0 }">
            ¥{{ Number(row.remainAmount || 0).toFixed(2) }}
          </span>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="$router.push(`/teacher/students/${row.studentId}`)">日历档案</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '../../components/PageHeader.vue'
import { onMounted, ref } from 'vue'
import { studentApi } from '../../api'

const rows = ref<any[]>([])
const q = ref('')

const MERGE_PROPS = ['studentId', 'studentName', 'phone']

function spanMethod({ row, column, rowIndex }: any) {
  const shouldMerge = MERGE_PROPS.includes(column.property) || column.label === '操作'
  if (!shouldMerge) return
  const first = rows.value.findIndex((r: any) => r.studentId === row.studentId)
  if (rowIndex !== first) return { rowspan: 0, colspan: 0 }
  return { rowspan: rows.value.filter((r: any) => r.studentId === row.studentId).length, colspan: 1 }
}

async function load() {
  const res: any = await studentApi.packageRows({ q: q.value, offset: 0, limit: 100 })
  rows.value = res.data
}
onMounted(load)
</script>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
.hint { font-size: 12px; color: var(--text-3); }
.neg { color: var(--danger-500); font-weight: 600; }
</style>
