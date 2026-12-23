<template>
  <div class="page fd-page">
    <PageHeader title="班级管理" subtitle="一个班级绑定一个上课类型与一名老师；扣课时可按班级覆盖">
      <el-button type="primary" :icon="Plus" @click="openCreate">新增班级</el-button>
    </PageHeader>

    <el-card>
      <template v-if="rows.length">
        <el-table :data="rows">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column label="班级名称" min-width="160">
            <template #default="{ row }">
              <span class="strong">{{ row.name }}</span>
            </template>
          </el-table-column>
          <el-table-column label="上课类型" width="150">
            <template #default="{ row }">{{ typeName(row.courseTypeId) }}</template>
          </el-table-column>
          <el-table-column label="授课老师" min-width="180">
            <template #default="{ row }">{{ teacherName(row.teacherId) }}</template>
          </el-table-column>
          <el-table-column label="所属公司" min-width="140">
            <template #default="{ row }">{{ teacherCompany(row.teacherId) }}</template>
          </el-table-column>
          <el-table-column label="扣课时" width="150">
            <template #default="{ row }">
              <span class="num">{{ deductOf(row) }}</span>
              <span v-if="row.deductHours == null" class="by-type">按类型</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag kind="entity" :code="row.status" /></template>
          </el-table-column>
          <el-table-column label="操作" width="200">
            <template #default="{ row }">
              <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" :icon="UserFilled" @click="openRoster(row)">学员名单</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <EmptyState
        v-else
        :icon="OfficeBuilding"
        title="还没有班级"
        desc="先建上课类型与老师，再建班级并加入学员，就能开始排课了。"
      >
        <el-button type="primary" @click="openCreate">新增班级</el-button>
      </EmptyState>
    </el-card>

    <el-dialog v-model="visible" :title="form.id ? '编辑班级' : '新增班级'" width="500px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="班级名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="上课类型">
          <el-select v-model="form.courseTypeId" style="width: 100%">
            <el-option v-for="t in types" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="授课老师">
          <el-select v-model="form.teacherId" style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="teacherLabel(t.name, t.company)" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="覆盖扣课时">
          <el-input-number v-model="form.deductHours" :min="0" :step="0.5" placeholder="留空按类型默认" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="rosterVisible" :title="`学员名单 - ${currentClazz?.name || ''}`" size="820px">
      <div class="join-bar">
        <el-select v-model="joinStudentId" placeholder="选择学员" filterable class="join-select">
          <el-option
            v-for="s in allStudents"
            :key="s.id"
            :label="`${s.name}（${s.hoursSummary || '未充课时'}）`"
            :value="s.id"
          />
        </el-select>
        <!-- 补录历史入班：可指定过去的入班时间，默认当前时刻 -->
        <el-date-picker
          v-model="joinAt"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          format="YYYY-MM-DD HH:mm"
          placeholder="入班时间"
          class="join-time"
        />
        <el-button type="primary" @click="doJoin">入班</el-button>
      </div>
      <el-table :data="rosterRows" empty-text="名单里还没有学员">
        <el-table-column prop="studentId" label="ID" width="70" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="hoursSummary" label="课时包" min-width="180" />
        <el-table-column label="入班时间" width="160">
          <template #default="{ row }"><span class="num">{{ fmt(row.joinedAt) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <StatusTag kind="entity" :code="row.leftAt ? 'DISABLED' : 'ACTIVE'" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button link type="primary" @click="openJoinEdit(row)">改入班时间</el-button>
            <el-popconfirm v-if="!row.leftAt" title="确认退班？" @confirm="doLeave(row)">
              <template #reference><el-button link type="danger">退班</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="joinEditVisible" title="修改入班时间" width="420px">
      <el-form label-width="90px">
        <el-form-item label="学员">
          <el-input :model-value="joinEditName" disabled />
        </el-form-item>
        <el-form-item label="入班时间">
          <el-date-picker
            v-model="joinEditAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            format="YYYY-MM-DD HH:mm"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="joinEditVisible = false">取消</el-button>
        <el-button type="primary" @click="saveJoinEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Edit, OfficeBuilding, Plus, UserFilled } from '@element-plus/icons-vue'
import { clazzApi, courseTypeApi, studentApi, teacherApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'
import { teacherLabel } from '../../utils/teacher'

const rows = ref<any[]>([])
const types = ref<any[]>([])
const teachers = ref<any[]>([])
const allStudents = ref<any[]>([])
const rosterRows = ref<any[]>([])
const visible = ref(false)
const rosterVisible = ref(false)
const joinStudentId = ref<number | null>(null)
const joinAt = ref('')
const joinEditVisible = ref(false)
const joinEditName = ref('')
const joinEditAt = ref('')
const joinEditStudentId = ref<number | null>(null)
const currentClazz = ref<any>(null)
const form = reactive<any>({ id: null, name: '', courseTypeId: null, teacherId: null, deductHours: null })

const typeName = (id: number) => types.value.find((t) => t.id === id)?.name || id
const teacherName = (id: number) => {
  const t = teachers.value.find((x) => x.id === id)
  return t ? teacherLabel(t.name, t.company) : id
}
const teacherCompany = (id: number) => teachers.value.find((t) => t.id === id)?.company || '-'
/** 班级未覆盖时，回退显示上课类型的扣课时，避免只写「按类型默认」看不到真实生效值 */
const deductOf = (row: any) => {
  if (row.deductHours != null) return row.deductHours
  const t = types.value.find((x) => x.id === row.courseTypeId)
  return t && t.deductHours != null ? t.deductHours : '-'
}
const fmt = (v: string) => (v ? String(v).replace('T', ' ').slice(0, 16) : '-')
/** 把后端时间转成日期选择器需要的 YYYY-MM-DD HH:mm:ss */
const toPickerTime = (v: any) => {
  if (!v) return nowDateTime()
  const s = String(v).replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : `${s.slice(0, 16)}:00`
}
function nowDateTime() {
  const d = new Date()
  const p = (n: number) => (n < 10 ? '0' + n : '' + n)
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

async function load() {
  const res: any = await clazzApi.list({ offset: 0, limit: 100 })
  rows.value = res.data
}
async function loadRefs() {
  types.value = ((await courseTypeApi.list({ offset: 0, limit: 100 })) as any).data
  teachers.value = ((await teacherApi.list({ offset: 0, limit: 100 })) as any).data
  allStudents.value = ((await studentApi.list({ offset: 0, limit: 200 })) as any).data
}
function openCreate() {
  Object.assign(form, { id: null, name: '', courseTypeId: null, teacherId: null, deductHours: null })
  visible.value = true
}
function openEdit(row: any) {
  Object.assign(form, row)
  visible.value = true
}
async function save() {
  if (form.id) await clazzApi.patch(form.id, form)
  else await clazzApi.create(form)
  ElMessage.success('已保存')
  visible.value = false
  load()
}
async function openRoster(row: any) {
  currentClazz.value = row
  joinStudentId.value = null
  joinAt.value = nowDateTime()
  rosterRows.value = (await clazzApi.roster(row.id)) as any
  rosterVisible.value = true
}
async function doJoin() {
  if (!joinStudentId.value) {
    ElMessage.warning('请选择学员')
    return
  }
  await clazzApi.join(currentClazz.value.id, {
    studentId: joinStudentId.value,
    joinedAt: joinAt.value || nowDateTime()
  })
  ElMessage.success('已入班')
  joinStudentId.value = null
  joinAt.value = nowDateTime()
  rosterRows.value = (await clazzApi.roster(currentClazz.value.id)) as any
}
function openJoinEdit(row: any) {
  joinEditStudentId.value = row.studentId
  joinEditName.value = row.name
  joinEditAt.value = toPickerTime(row.joinedAt)
  joinEditVisible.value = true
}
async function saveJoinEdit() {
  if (!joinEditAt.value) {
    ElMessage.warning('请选择入班时间')
    return
  }
  await clazzApi.updateJoinedAt(currentClazz.value.id, joinEditStudentId.value as number, {
    joinedAt: joinEditAt.value
  })
  ElMessage.success('入班时间已更新')
  joinEditVisible.value = false
  rosterRows.value = (await clazzApi.roster(currentClazz.value.id)) as any
}
async function doLeave(row: any) {
  await clazzApi.leave(currentClazz.value.id, row.studentId)
  ElMessage.success('已退班')
  rosterRows.value = (await clazzApi.roster(currentClazz.value.id)) as any
}
onMounted(async () => {
  await loadRefs()
  load()
})
</script>

<style scoped>
.strong {
  font-weight: var(--fw-medium);
  color: var(--text-1);
}
.by-type {
  margin-left: 6px;
  font-size: var(--fs-xs);
  color: var(--text-3);
}
.join-bar {
  margin-bottom: var(--sp-3);
  display: flex;
  gap: var(--sp-2);
}
.join-select {
  width: 240px;
}
.join-time {
  width: 210px;
}
</style>
