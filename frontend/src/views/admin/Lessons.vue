<template>
  <div class="page fd-page">
    <PageHeader title="排课管理" subtitle="按班级筛选课次；批量排课会按星期生成一段时间的课表">
      <el-button type="primary" @click="openBatch">批量排课</el-button>
    </PageHeader>

    <el-card>
    <template #header>
      <div class="fd-toolbar bar">
        <div class="fd-toolbar__filters">
          <el-select v-model="filter.clazzId" placeholder="班级" clearable class="fd-toolbar__select fd-toolbar__select--wide">
            <el-option v-for="c in clazzes" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-date-picker
            v-model="filter.range"
            class="fd-toolbar__date"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
          />
          <el-select v-model="filter.status" placeholder="状态" clearable class="fd-toolbar__select">
            <el-option v-for="opt in LESSON_STATUS_OPTIONS" :key="opt.value"
                       :label="opt.label" :value="opt.value" />
          </el-select>
          <el-button @click="onSearch">查询</el-button>
        </div>
      </div>
    </template>

    <el-table v-loading="loading" :data="rows" empty-text="该条件下没有课次（先去「批量排课」或调整筛选）">
      <el-table-column prop="lessonDate" label="日期" width="120" />
      <el-table-column label="时间" width="140">
        <template #default="{ row }">{{ hm(row.startTime) }}–{{ hm(row.endTime) }}</template>
      </el-table-column>
      <el-table-column prop="clazzName" label="班级" />
      <el-table-column label="老师" min-width="160">
        <template #default="{ row }">{{ teacherLabel(row.teacherName, row.teacherCompany) }}</template>
      </el-table-column>
      <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
      <el-table-column prop="deductHours" label="扣课时" width="90" />
      <el-table-column label="点名进度" width="110">
        <template #default="{ row }">{{ row.markedCount }}/{{ row.rosterCount }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="lessonStatusTagType(row.status)">
            {{ lessonStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="{ row }">
          <el-button link type="primary" :disabled="row.status === 'CANCELLED'" @click="openEdit(row)">改期</el-button>
          <el-popconfirm v-if="row.status !== 'CANCELLED'" title="取消将自动冲正已扣课时，确认？"
                         @confirm="cancel(row)">
            <template #reference><el-button link type="danger">取消</el-button></template>
          </el-popconfirm>
          <!-- 排错或录错时直接删掉，列表不再保留这条课次 -->
          <el-popconfirm title="删除后课次会从课表移除，已扣课时会加回，确认？"
                         @confirm="removeLesson(row)">
            <template #reference><el-button link type="danger">删除</el-button></template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="total, sizes, prev, pager, next, jumper"
                     :total="page.total" :page-size="page.limit" :page-sizes="[15, 20, 50, 100, 200]"
                     :current-page="Math.floor(page.offset / page.limit) + 1"
                     @current-change="onPageChange" @size-change="onSizeChange" />
    </div>

    <el-dialog v-model="batchVisible" title="批量排课" width="560px">
      <el-form :model="batch" label-width="100px">
        <el-form-item label="班级">
          <el-select v-model="batch.clazzId" style="width: 100%" @change="onBatchClazzChange">
            <el-option v-for="c in clazzes" :key="c.id" :label="clazzLabel(c)" :value="c.id" />
          </el-select>
        </el-form-item>
        <!-- 上课类型跟班级走；老师可改，默认带出班级授课老师 -->
        <el-form-item label="上课类型">
          <el-input :model-value="batchCourseTypeName" disabled />
        </el-form-item>
        <el-form-item label="授课老师">
          <el-select v-model="batch.teacherId" style="width: 100%" placeholder="请选择授课老师" filterable>
            <el-option v-for="t in teachers" :key="t.id" :label="teacherLabel(t.name, t.company)" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="星期">
          <el-checkbox-group v-model="batch.weekdays">
            <el-checkbox v-for="w in weekOptions" :key="w.value" :label="w.value">{{ w.label }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="日期区间">
          <el-date-picker
            v-model="batch.range"
            class="fd-form-date"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
          />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-time-picker v-model="batch.startTime" value-format="HH:mm:ss" format="HH:mm" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-time-picker v-model="batch.endTime" value-format="HH:mm:ss" format="HH:mm" />
        </el-form-item>
        <el-form-item label="跳过节假日">
          <el-switch v-model="batch.skipHolidays" active-text="自动跳过法定节假日" inactive-text="假日也排课" />
          <div class="hint" style="margin-top: 4px">
            已录入的节假日：元旦（2027-01-01~03）、春节（2027-02-06）。
            跨元旦/春节批量排课时，这几天不会生成课次。
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" @click="saveBatch">排课</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="调整课次" width="460px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="日期">
          <el-date-picker v-model="editForm.lessonDate" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-time-picker v-model="editForm.startTime" value-format="HH:mm:ss" format="HH:mm" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-time-picker v-model="editForm.endTime" value-format="HH:mm:ss" format="HH:mm" />
        </el-form-item>
        <el-form-item label="老师">
          <el-select v-model="editForm.teacherId" style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="teacherLabel(t.name, t.company)" :value="t.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
// 时间显示统一成 HH:mm（去掉秒、避免表格里折行）
const hm = (t: any) => (t ? String(t).slice(0, 5) : '')
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { clazzApi, courseTypeApi, lessonApi, teacherApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import { teacherLabel } from '../../utils/teacher'
import {
  LESSON_STATUS_OPTIONS,
  lessonStatusLabel,
  lessonStatusTagType
} from '../../utils/labels'

const rows = ref<any[]>([])
const loading = ref(false)

// 默认每页 15 条，方便一屏看完当前页
const page = ref({ offset: 0, limit: 15, total: 0 })
const clazzes = ref<any[]>([])
const teachers = ref<any[]>([])
const courseTypes = ref<any[]>([])
const batchVisible = ref(false)
const editVisible = ref(false)
const filter = reactive<any>({ clazzId: null, status: null, range: null })
const batch = reactive<any>({
  clazzId: null,
  teacherId: null,
  weekdays: [6],
  range: null,
  startTime: '09:00:00',
  endTime: '10:30:00',
  skipHolidays: true
})
const editForm = reactive<any>({ id: null, lessonDate: null, startTime: null, endTime: null, teacherId: null })
const weekOptions = [
  { value: 1, label: '周一' }, { value: 2, label: '周二' }, { value: 3, label: '周三' },
  { value: 4, label: '周四' }, { value: 5, label: '周五' }, { value: 6, label: '周六' }, { value: 7, label: '周日' }
]

async function load() {
  const params: any = { offset: page.value.offset, limit: page.value.limit }
  if (filter.clazzId) params.clazzId = filter.clazzId
  if (filter.status) params.status = filter.status
  if (filter.range) {
    params.from = filter.range[0]
    params.to = filter.range[1]
  }
  loading.value = true
  try {
    const res: any = await lessonApi.list(params)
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
/** 班级下拉同时带出上课类型，避免只看到班名不知道教哪门课 */
function clazzLabel(c: any) {
  const typeName = courseTypeName(c.courseTypeId)
  const teacher = teachers.value.find((t) => t.id === c.teacherId)
  const company = teacher && teacher.company ? teacher.company : ''
  const bits = [c.name]
  if (typeName) bits.push(typeName)
  if (company) bits.push(company)
  return bits.join(' · ')
}
function courseTypeName(id: number) {
  return courseTypes.value.find((t) => t.id === id)?.name || ''
}
const batchCourseTypeName = computed(() => {
  const clazz = clazzes.value.find((c) => c.id === batch.clazzId)
  return clazz ? courseTypeName(clazz.courseTypeId) : ''
})
/** 选班后默认带出班级老师，仍允许改成其他老师 */
function onBatchClazzChange(clazzId: number) {
  const clazz = clazzes.value.find((c) => c.id === clazzId)
  batch.teacherId = clazz && clazz.teacherId ? clazz.teacherId : null
}
async function loadRefs() {
  clazzes.value = ((await clazzApi.list({ offset: 0, limit: 100 })) as any).data || []
  courseTypes.value = ((await courseTypeApi.list({ offset: 0, limit: 100 })) as any).data || []
  const teacherRows = ((await teacherApi.list({ offset: 0, limit: 100 })) as any).data || []
  teachers.value = teacherRows.filter((t: any) => t.status !== 'DISABLED')
}
async function openBatch() {
  await loadRefs()
  batch.clazzId = null
  batch.teacherId = null
  batchVisible.value = true
}
async function saveBatch() {
  if (!batch.clazzId || !batch.range) {
    ElMessage.warning('请选择班级与日期区间')
    return
  }
  if (!batch.teacherId) {
    ElMessage.warning('请选择授课老师')
    return
  }
  try {
    const res: any = await lessonApi.batchCreate({
      clazzId: batch.clazzId,
      teacherId: batch.teacherId,
      fromDate: batch.range[0],
      toDate: batch.range[1],
      weekdays: batch.weekdays,
      startTime: batch.startTime,
      endTime: batch.endTime,
      skipHolidays: batch.skipHolidays
    })
    const n = Array.isArray(res) ? res.length : 0
    ElMessage.success('排课完成：生成 ' + n + ' 节课' + (batch.skipHolidays ? '（已自动跳过法定节假日）' : ''))
    batchVisible.value = false
    load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '排课失败')
  }
}
function openEdit(row: any) {
  Object.assign(editForm, {
    id: row.id, lessonDate: row.lessonDate, startTime: row.startTime,
    endTime: row.endTime, teacherId: row.teacherId
  })
  editVisible.value = true
}
async function saveEdit() {
  await lessonApi.patch(editForm.id, {
    lessonDate: editForm.lessonDate, startTime: editForm.startTime,
    endTime: editForm.endTime, teacherId: editForm.teacherId
  })
  ElMessage.success('已保存')
  editVisible.value = false
  load()
}
async function cancel(row: any) {
  await lessonApi.patch(row.id, { status: 'CANCELLED' })
  ElMessage.success('已取消并冲正')
  load()
}
async function removeLesson(row: any) {
  await lessonApi.remove(row.id)
  ElMessage.success('已删除课次')
  load()
}
onMounted(async () => {
  await loadRefs()
  load()
})
</script>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>
