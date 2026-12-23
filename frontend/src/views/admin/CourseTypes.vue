<template>
  <div class="page fd-page">
  <PageHeader title="上课类型" subtitle="课程即扣课时与计价依据：排课按这里的扣课时，充值按这里的单价">
    <el-button type="primary" :icon="Plus" @click="openCreate">新增类型</el-button>
  </PageHeader>

  <el-card>
    <template #header>
      <div class="bar">
        <span class="hint">改名会影响已挂着课时的班级，慎改；扣课时与单价可随时调，历史流水不变</span>
      </div>
    </template>
    <el-table :data="rows" empty-text="暂无数据">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="deductHours" label="默认扣课时" width="120" />
      <el-table-column label="单价（元/课时）" width="140">
        <template #default="{ row }">¥{{ Number(row.unitPrice || 0).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">{{ entityStatusLabel(row.status) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-popconfirm :title="row.status === 'ACTIVE' ? '确认停用？' : '确认启用？'"
                         @confirm="toggle(row)">
            <template #reference>
              <el-button link type="danger">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" :title="form.id ? '编辑上课类型' : '新增上课类型'" width="460px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="默认扣课时">
          <el-input-number v-model="form.deductHours" :min="0" :step="0.5" />
        </el-form-item>
        <el-form-item label="单价(元/课时)">
          <el-input-number v-model="form.unitPrice" :min="0" :step="10" />
          <span class="hint">充值时默认取此价，可当次改；改价不影响已充课时</span>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { courseTypeApi } from '../../api'
import { entityStatusLabel } from '../../utils/labels'

const rows = ref<any[]>([])
const visible = ref(false)
const form = reactive<any>({ id: null, name: '', deductHours: 1, unitPrice: 0, remark: '' })

async function load() {
  const res: any = await courseTypeApi.list({ offset: 0, limit: 100 })
  rows.value = res.data
}
function openCreate() {
  Object.assign(form, { id: null, name: '', deductHours: 1, unitPrice: 0, remark: '' })
  visible.value = true
}
function openEdit(row: any) {
  Object.assign(form, row)
  visible.value = true
}
async function save() {
  if (form.id) await courseTypeApi.patch(form.id, form)
  else await courseTypeApi.create(form)
  ElMessage.success('已保存')
  visible.value = false
  load()
}
async function toggle(row: any) {
  await courseTypeApi.patch(row.id, { name: row.name, deductHours: row.deductHours,
    unitPrice: row.unitPrice, remark: row.remark,
    status: row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE' })
  load()
}
onMounted(load)
</script>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
.hint { margin-left: 10px; font-size: 12px; color: var(--text-3); }
</style>
