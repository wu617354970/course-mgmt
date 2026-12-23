<template>
  <div class="page fd-page fd-students">
  <PageHeader
    title="学员管理"
    subtitle="一个课时包一行：各科课时独立、单价独立，不跨课程相加"
  >
    <el-button type="primary" :icon="Plus" @click="openCreate">新增学员</el-button>
  </PageHeader>

  <el-card>
    <template #header>
      <div class="fd-toolbar bar">
        <div class="fd-toolbar__filters">
          <el-input v-model="q" placeholder="姓名/电话" class="fd-toolbar__search" clearable :prefix-icon="Search" />
          <el-button @click="onSearch">查询</el-button>
        </div>
      </div>
    </template>

    <!-- 压窄资料列，把宽度留给操作列，保证按钮单行排开 -->
    <el-table
      v-loading="loading"
      :data="rows"
      border
      class="fd-students__table"
      :span-method="spanMethod"
      :row-class-name="rowClass"
      empty-text="没有学员（试试清空搜索条件，或新增一个）"
    >
      <el-table-column prop="studentId" label="学员ID" width="72" align="center" />
      <el-table-column prop="studentName" label="姓名" width="80" show-overflow-tooltip />
      <el-table-column prop="phone" label="电话" width="112" />
      <el-table-column label="课程" min-width="88">
        <template #default="{ row }">
          <el-tag v-if="row.hasPackage" size="small">{{ row.courseTypeName }}</el-tag>
          <span v-else class="hint">未充课时</span>
        </template>
      </el-table-column>
      <el-table-column label="单价(元/课时)" width="112" align="right">
        <template #default="{ row }">
          <span v-if="row.hasPackage">{{ money(row.avgPrice) }}</span>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <el-table-column label="累计充值课时" width="112" align="right">
        <template #default="{ row }">
          <span v-if="row.hasPackage">{{ row.totalHours }}</span>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <el-table-column label="剩余课时" width="84" align="right">
        <template #default="{ row }">
          <el-tag v-if="row.hasPackage" :type="Number(row.remainHours) < 4 ? 'danger' : 'success'">
            {{ row.remainHours }}
          </el-tag>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <el-table-column label="剩余折合金额" width="116" align="right">
        <template #default="{ row }">
          <span v-if="row.hasPackage" :class="{ neg: Number(row.remainAmount) < 0 }">
            ¥{{ money(row.remainAmount) }}
          </span>
          <span v-else class="hint">-</span>
        </template>
      </el-table-column>
      <!-- 必须保留 prop=status：spanMethod 靠 column.property 合并单元格 -->
      <el-table-column prop="status" label="状态" width="64" align="center">
        <template #default="{ row }">{{ entityStatusLabel(row.status) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="440" class-name="fd-students__ops">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="success" @click="$router.push(`/admin/students/${row.studentId}`)">日历档案</el-button>
          <el-button link type="warning" @click="openManual(row)">登记上课</el-button>
          <el-button link type="success" @click="openTopUp(row)">充课时</el-button>
          <el-button link @click="openLedger(row)">流水</el-button>
          <el-dropdown trigger="click" class="more-ops">
            <el-button link type="info">更多<el-icon class="caret"><ArrowDown /></el-icon></el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="openAdjust(row)">调账</el-dropdown-item>
                <el-dropdown-item @click="openAccount(row)">开账号</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="total, sizes, prev, pager, next, jumper"
                     :total="page.total" :page-size="page.limit" :page-sizes="[15, 20, 50, 100, 200]"
                     :current-page="Math.floor(page.offset / page.limit) + 1"
                     @current-change="onPageChange" @size-change="onSizeChange" />
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑学员' : '新增学员'" width="440px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item v-if="form.id" label="状态">
          <el-select v-model="form.status">
            <el-option v-for="opt in ENTITY_STATUS_OPTIONS" :key="opt.value"
                       :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="hoursVisible" :title="hoursMode === 'TOP_UP' ? '充课时' : '调账（可负）'" width="500px">
      <el-alert type="info" :closable="false" style="margin-bottom: 12px"
                title="课时按课程分账、按单价算钱：英语和数学是两个独立的课时包，各自有余额和单价，互不共享。" />
      <el-form :model="hoursForm" label-width="110px">
        <el-form-item label="课程">
          <el-select v-model="hoursForm.courseTypeId" style="width: 100%" placeholder="选择充哪个课程包">
            <el-option v-for="c in courseTypes" :key="c.id"
                       :label="`${c.name}（每次扣 ${c.deductHours}，单价 ${money(c.unitPrice)}）`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="该课程现有">
          <span>{{ currentCourseRemain }}</span>
        </el-form-item>
        <el-form-item label="课时数">
          <el-input-number v-model="hoursForm.hours" :step="1" />
        </el-form-item>
        <el-form-item label="单价(元/课时)">
          <el-input-number v-model="hoursForm.unitPrice" :min="0" :step="10"
                           :disabled="hoursMode !== 'TOP_UP'" />
          <span class="hint">默认取课程挂牌价，可改（涨价只影响新充的课时）</span>
        </el-form-item>
        <el-form-item label="本次金额">
          <span class="amount">¥{{ amountPreview }}</span>
        </el-form-item>
        <el-form-item v-if="hoursMode === 'TOP_UP'" label="缴费时间">
          <el-date-picker
            v-model="hoursForm.paidAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            format="YYYY-MM-DD HH:mm"
            style="width: 100%"
          />
          <span class="hint">补录历史缴费时可改成当时的缴费时间；有效期从缴费日起算</span>
        </el-form-item>
        <el-form-item v-if="hoursMode === 'TOP_UP'" label="有效期">
          <el-select v-model="hoursForm.validMonths" style="width: 100%">
            <el-option :value="12" label="12 个月（默认，行业常见）" />
            <el-option :value="6" label="6 个月" />
            <el-option :value="24" label="24 个月" />
            <el-option :value="0" label="永久有效（不设到期）" />
          </el-select>
          <span class="hint">到期后不可再扣课时，但剩余课时仍可退费；续费取「原到期日」与「缴费日+N 个月」的较晚者</span>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="hoursForm.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="hoursVisible = false">取消</el-button>
        <el-button type="primary" @click="saveHours">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="accVisible" title="开通登录账号" width="420px">
      <el-form :model="accForm" label-width="90px">
        <el-form-item label="登录名"><el-input v-model="accForm.username" /></el-form-item>
        <el-form-item label="初始密码"><el-input v-model="accForm.password" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="accVisible = false">取消</el-button>
        <el-button type="primary" @click="saveAccount">开通</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="ledgerVisible" title="课时流水" size="960px">
      <el-table :data="ledgers" empty-text="暂无数据">
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="ledgerTypeTagType(row.type)">{{ ledgerTypeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="courseTypeName" label="课程" width="110" />
        <el-table-column label="上课日期" width="120">
          <template #default="{ row }">{{ row.lessonDate || '-' }}</template>
        </el-table-column>
        <el-table-column prop="changeHours" label="课时变动" width="100" />
        <el-table-column prop="balanceAfter" label="课时余额" width="100" />
        <el-table-column label="金额(元)" width="110" align="right">
          <template #default="{ row }">
            <span v-if="Number(row.amount)">{{ money(row.amount) }}</span>
            <span v-else class="hint">-</span>
          </template>
        </el-table-column>
        <el-table-column label="单价" width="90" align="right">
          <template #default="{ row }">
            <span v-if="row.unitPrice != null">{{ money(row.unitPrice) }}</span>
            <span v-else class="hint">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" />
        <!-- 固定在右侧，避免流水列较多时把操作按钮挤出可视区 -->
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canCorrect(row)" link type="primary" @click="openLedgerEdit(row)">修改</el-button>
            <el-button v-if="canCorrect(row)" link type="danger" @click="removeLedger(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="ledgerEditVisible" title="修改流水" width="480px">
      <el-form :model="ledgerEdit" label-width="100px">
        <el-form-item label="类型">
          <el-input :model-value="ledgerTypeLabel(ledgerEdit.type)" disabled />
        </el-form-item>
        <el-form-item v-if="ledgerEdit.type !== 'CONSUME'" label="课程">
          <el-select v-model="ledgerEdit.courseTypeId" style="width: 100%">
            <el-option v-for="c in courseTypes" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-else label="课程">
          <el-input :model-value="ledgerEdit.courseTypeName" disabled />
        </el-form-item>
        <el-form-item :label="ledgerEdit.type === 'CONSUME' ? '扣课时' : '课时数'">
          <el-input-number v-model="ledgerEdit.hours" :step="0.5" />
        </el-form-item>
        <el-form-item v-if="ledgerEdit.type === 'TOP_UP' || Number(ledgerEdit.hours) > 0" label="单价">
          <el-input-number v-model="ledgerEdit.unitPrice" :min="0" :step="10" />
        </el-form-item>
        <el-form-item label="流水时间">
          <el-date-picker
            v-model="ledgerEdit.occurredAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            format="YYYY-MM-DD HH:mm"
            style="width: 100%"
          />
        </el-form-item>
        <template v-if="ledgerEdit.type === 'CONSUME' && ledgerEdit.lessonSource === 'MANUAL'">
          <el-form-item label="上课日期">
            <el-date-picker v-model="ledgerEdit.lessonDate" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <el-form-item label="时间段">
            <el-time-picker v-model="ledgerEdit.startTime" value-format="HH:mm:ss" format="HH:mm" style="width: 120px" />
            <span style="margin: 0 6px">-</span>
            <el-time-picker v-model="ledgerEdit.endTime" value-format="HH:mm:ss" format="HH:mm" style="width: 120px" />
          </el-form-item>
        </template>
        <el-form-item label="备注"><el-input v-model="ledgerEdit.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ledgerEditVisible = false">取消</el-button>
        <el-button type="primary" @click="saveLedgerEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="mcVisible" title="登记上课（手工扣课时）" width="540px">
      <el-alert type="info" :closable="false" style="margin-bottom: 12px"
                title="用于补课 / 临时插课 / 忘了点名后补录：会生成一条临时课次与到课记录，日历、到课率、净消耗同步联动。" />
      <el-form :model="mcForm" label-width="100px">
        <el-form-item label="学员">
          <el-input :model-value="mcStudentName" disabled />
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="mcForm.clazzId" style="width: 100%" placeholder="只能选该学员在班的班级"
                     @change="onClazzChange">
            <el-option v-for="c in mcClasses" :key="c.clazzId"
                       :label="`${c.clazzName}${c.teacherCompany ? ' · ' + c.teacherCompany : ''}（${c.courseTypeName || ''} 扣 ${c.deductHours}）`" :value="c.clazzId" />
          </el-select>
        </el-form-item>
        <el-form-item label="扣哪个课程包">
          <span>{{ mcCourseName || '-' }}</span>
          <span class="hint">按班级所属课程扣，不扣其他课程</span>
        </el-form-item>
        <el-form-item label="上课日期">
          <el-date-picker v-model="mcForm.lessonDate" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="时间段">
          <el-time-picker v-model="mcForm.startTime" value-format="HH:mm:ss" format="HH:mm" style="width: 120px" />
          <span style="margin: 0 6px">-</span>
          <el-time-picker v-model="mcForm.endTime" value-format="HH:mm:ss" format="HH:mm" style="width: 120px" />
        </el-form-item>
        <el-form-item label="扣课时">
          <el-input-number v-model="mcForm.deductHours" :min="0" :step="0.5"
                           :placeholder="`留空按班级默认（${mcDefaultDeduct ?? '-'}）`" />
          <span class="hint">留空 = 班级默认 {{ mcDefaultDeduct ?? '-' }}</span>
        </el-form-item>
        <el-form-item label="用补课凭证">
          <el-select v-model="mcForm.makeupCreditId" clearable style="width: 100%"
                     placeholder="不用凭证（正常扣课时）">
            <el-option v-for="c in mcCredits" :key="c.id" :value="c.id"
                       :label="`${c.courseTypeName} ${c.hours} 课时（来源 ${c.sourceLessonDate}，有效期至 ${c.expireDate || '无'}）`" />
          </el-select>
          <span class="hint">选了凭证 = 补之前请假落下的那节课，不再扣课时余额</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="mcForm.remark" placeholder="如：周三补课" maxlength="100" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="mcVisible = false">取消</el-button>
        <el-button type="primary" :loading="mcSaving" @click="saveManual">登记并扣课时</el-button>
      </template>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import PageHeader from '../../components/PageHeader.vue'
import { courseTypeApi, ledgerApi, studentApi } from '../../api'
import {
  ENTITY_STATUS_OPTIONS,
  entityStatusLabel,
  ledgerTypeLabel,
  ledgerTypeTagType
} from '../../utils/labels'

const rows = ref<any[]>([])
const q = ref('')
const loading = ref(false)

// 默认每页 15 条，方便一屏看完当前页
const page = ref({ offset: 0, limit: 15, total: 0 })
const visible = ref(false)
const hoursVisible = ref(false)
const accVisible = ref(false)
const ledgerVisible = ref(false)
const ledgers = ref<any[]>([])
const courseTypes = ref<any[]>([])
const form = reactive<any>({ id: null, name: '', phone: '', status: 'ACTIVE' })
const hoursForm = reactive<any>({
  courseTypeId: null, hours: 10, unitPrice: 0, validMonths: 12, remark: '', paidAt: ''
})
const ledgerEditVisible = ref(false)
const ledgerEdit = reactive<any>({
  id: null, type: '', courseTypeId: null, courseTypeName: '', hours: 0, unitPrice: 0,
  occurredAt: '', remark: '', lessonDate: '', startTime: '', endTime: '', lessonSource: ''
})
const ledgerStudentId = ref<number | null>(null)
const accForm = reactive<any>({ username: '', password: '' })
const hoursMode = ref('TOP_UP')
let currentId: number | null = null
let currentPackages: any[] = []

function money(v: any) {
  if (v === null || v === undefined || v === '') return '-'
  return Number(v).toFixed(2)
}

/** 后端 LocalDateTime 序列化成 ISO（2026-11-09T19:08:59），表格里显示成「2026-11-09 19:08」 */
function fmtTime(v: any) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
}

const currentCourseRemain = computed(() => {
  const p = currentPackages.find((x) => x.courseTypeId === hoursForm.courseTypeId)
  return p ? `${p.remainHours} 课时（该课程均价 ${money(p.avgPrice)} 元）` : '0（该课程还没有课时包）'
})

const amountPreview = computed(() => {
  if (hoursMode.value !== 'TOP_UP') return '-'
  const h = Number(hoursForm.hours || 0)
  const p = Number(hoursForm.unitPrice || 0)
  if (!h) return '0.00'
  return (h * p).toFixed(2)
})

// 选课程时自动带出该课程的挂牌单价
watch(
  () => hoursForm.courseTypeId,
  (id) => {
    const c = courseTypes.value.find((x) => x.id === id)
    if (c) hoursForm.unitPrice = Number(c.unitPrice || 0)
  }
)

async function loadCourses() {
  try {
    const res: any = await courseTypeApi.list({ offset: 0, limit: 100 })
    courseTypes.value = res.data || []
  } catch (e) {
    courseTypes.value = []
  }
}

// ---------- 一个课时包一行：同学员的信息列纵向合并 ----------
const MERGE_PROPS = ['studentId', 'studentName', 'phone', 'status']

function spanMethod({ row, column, rowIndex }: any) {
  const shouldMerge = MERGE_PROPS.includes(column.property) || column.label === '操作'
  if (!shouldMerge) return
  const first = rows.value.findIndex((r: any) => r.studentId === row.studentId)
  if (rowIndex !== first) return { rowspan: 0, colspan: 0 }
  const count = rows.value.filter((r: any) => r.studentId === row.studentId).length
  return { rowspan: count, colspan: 1 }
}

function rowClass({ row }: any) {
  return row.hasPackage ? '' : 'row-empty'
}

// ---- 手工课消登记 ----
const mcVisible = ref(false)
const mcSaving = ref(false)
const mcClasses = ref<any[]>([])
const mcStudentName = ref('')
const mcDefaultDeduct = ref<any>(null)
const mcCourseName = ref('')
const mcForm = reactive<any>({
  studentId: null, clazzId: null, lessonDate: null,
  startTime: '09:00:00', endTime: '10:00:00', deductHours: null, makeupCreditId: null, remark: ''
})
const mcCredits = ref<any[]>([])

function todayStr() {
  const d = new Date()
  const p = (n: number) => (n < 10 ? '0' + n : '' + n)
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

/** 当前时刻，供缴费时间默认值 */
function nowDateTime() {
  const d = new Date()
  const p = (n: number) => (n < 10 ? '0' + n : '' + n)
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

/** 把后端时间转成日期选择器需要的 YYYY-MM-DD HH:mm:ss */
function toPickerTime(v: any) {
  if (!v) return nowDateTime()
  const s = String(v).replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : `${s.slice(0, 16)}:00`
}

async function openManual(row: any) {
  mcStudentName.value = row.studentName
  Object.assign(mcForm, {
    studentId: row.studentId, clazzId: null, lessonDate: todayStr(),
    startTime: '09:00:00', endTime: '10:00:00', deductHours: null, makeupCreditId: null, remark: ''
  })
  try {
    mcClasses.value = (await studentApi.classes(row.studentId)) as any
  } catch (e) {
    mcClasses.value = []
  }
  mcCourseName.value = ''
  // D33：拉该学员还在有效期内的待补课时凭证，让“补课”能被核销
  try {
    mcCredits.value = (await studentApi.makeupCredits(row.studentId, { status: 'OPEN' })) as any
  } catch (e) {
    mcCredits.value = []
  }
  if (mcClasses.value.length === 1) {
    mcForm.clazzId = mcClasses.value[0].clazzId
    onClazzChange()
  }
  mcVisible.value = true
}

function onClazzChange() {
  const c = mcClasses.value.find((x) => x.clazzId === mcForm.clazzId)
  mcDefaultDeduct.value = c ? c.deductHours : null
  mcCourseName.value = c ? c.courseTypeName : ''
  mcForm.deductHours = null
}

async function saveManual() {
  if (!mcForm.clazzId || !mcForm.lessonDate) {
    ElMessage.warning('请选择班级与上课日期')
    return
  }
  if (!mcClasses.value.length) {
    ElMessage.warning('该学员没有在班班级，请先入班')
    return
  }
  mcSaving.value = true
  try {
    const res: any = await studentApi.manualConsume(mcForm.studentId, {
      clazzId: mcForm.clazzId,
      lessonDate: mcForm.lessonDate,
      startTime: mcForm.startTime,
      endTime: mcForm.endTime,
      deductHours: mcForm.deductHours,
      makeupCreditId: mcForm.makeupCreditId || null,
      remark: mcForm.remark
    })
    if (res.warning && res.warning.length) {
      ElMessage.warning(`已登记，但${res.warning[0].message}`)
    } else if (mcForm.makeupCreditId) {
      ElMessage.success(`已用补课凭证核销，本次不扣课时，余额仍为 ${res.remainHoursAfter}`)
    } else {
      ElMessage.success(`已登记：扣 ${res.deductHours} 课时，剩余 ${res.remainHoursAfter}`)
    }
    mcVisible.value = false
    load()
  } finally {
    mcSaving.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const res: any = await studentApi.packageRows({
      q: q.value, offset: page.value.offset, limit: page.value.limit
    })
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
function openCreate() {
  Object.assign(form, { id: null, name: '', phone: '', status: 'ACTIVE' })
  visible.value = true
}
function openEdit(row: any) {
  Object.assign(form, { id: row.studentId, name: row.studentName, phone: row.phone, status: row.status })
  visible.value = true
}
async function save() {
  if (form.id) await studentApi.patch(form.id, { name: form.name, phone: form.phone, status: form.status })
  else await studentApi.create({ name: form.name, phone: form.phone })
  ElMessage.success('已保存')
  visible.value = false
  load()
}
async function openTopUp(row: any) {
  currentId = row.studentId
  hoursMode.value = 'TOP_UP'
  await prepareHours(row, 10)
}
async function openAdjust(row: any) {
  currentId = row.studentId
  hoursMode.value = 'ADJUST'
  await prepareHours(row, -1)
}
async function prepareHours(row: any, hours: number) {
  // 需要该学员全部课时包（列表一行只有一个），重新取一次
  try {
    currentPackages = (await studentApi.courseHours(row.studentId)) as any
  } catch (e) {
    currentPackages = []
  }
  hoursForm.hours = hours
  hoursForm.validMonths = 12
  hoursForm.remark = ''
  hoursForm.paidAt = nowDateTime()
  if (row.hasPackage && row.courseTypeId) {
    hoursForm.courseTypeId = row.courseTypeId
  } else {
    hoursForm.courseTypeId = currentPackages.length
      ? currentPackages[0].courseTypeId
      : (courseTypes.value[0]?.id ?? null)
  }
  const c = courseTypes.value.find((x) => x.id === hoursForm.courseTypeId)
  hoursForm.unitPrice = c ? Number(c.unitPrice || 0) : 0
  hoursVisible.value = true
}
async function saveHours() {
  if (!hoursForm.courseTypeId) {
    ElMessage.warning('请先选择课程（课时按课程分账）')
    return
  }
  const payload: any = {
    courseTypeId: hoursForm.courseTypeId,
    hours: hoursForm.hours,
    unitPrice: hoursForm.unitPrice,
    remark: hoursForm.remark
  }
  if (hoursMode.value === 'TOP_UP') {
    // D32：充值同时写有效期（0 = 永久；不传 = 12 个月）
    payload.validMonths = hoursForm.validMonths
    payload.paidAt = hoursForm.paidAt || nowDateTime()
    await studentApi.topUp(currentId as number, payload)
  } else {
    await studentApi.adjust(currentId as number, payload)
  }
  ElMessage.success('已提交')
  hoursVisible.value = false
  load()
}
function openAccount(row: any) {
  currentId = row.studentId
  accForm.username = ''
  accForm.password = ''
  accVisible.value = true
}
async function saveAccount() {
  await studentApi.createAccount(currentId as number, accForm)
  ElMessage.success('账号已开通')
  accVisible.value = false
}
async function openLedger(row: any) {
  ledgerStudentId.value = row.studentId
  const res: any = await ledgerApi.list({ studentId: row.studentId, offset: 0, limit: 100 })
  ledgers.value = res.data
  ledgerVisible.value = true
}

/** 充值、调账、消耗可以改或删；退费和冲正走原业务 */
function canCorrect(row: any) {
  return row.type === 'TOP_UP' || row.type === 'ADJUST' || row.type === 'CONSUME'
}

async function refreshLedgers() {
  if (!ledgerStudentId.value) return
  const res: any = await ledgerApi.list({ studentId: ledgerStudentId.value, offset: 0, limit: 100 })
  ledgers.value = res.data
  load()
}

function openLedgerEdit(row: any) {
  const hours = row.type === 'CONSUME' ? Math.abs(Number(row.changeHours || 0)) : Number(row.changeHours || 0)
  Object.assign(ledgerEdit, {
    id: row.id,
    type: row.type,
    courseTypeId: row.courseTypeId,
    courseTypeName: row.courseTypeName || '',
    hours,
    unitPrice: row.unitPrice == null ? 0 : Number(row.unitPrice),
    occurredAt: toPickerTime(row.createdAt),
    remark: row.remark || '',
    lessonDate: row.lessonDate || '',
    startTime: row.startTime || '',
    endTime: row.endTime || '',
    lessonSource: row.lessonSource || ''
  })
  ledgerEditVisible.value = true
}

async function saveLedgerEdit() {
  if (!ledgerEdit.hours) {
    ElMessage.warning('请填写课时')
    return
  }
  const payload: any = {
    hours: ledgerEdit.hours,
    unitPrice: ledgerEdit.unitPrice,
    remark: ledgerEdit.remark,
    occurredAt: ledgerEdit.occurredAt,
    courseTypeId: ledgerEdit.courseTypeId
  }
  if (ledgerEdit.type === 'CONSUME' && ledgerEdit.lessonSource === 'MANUAL') {
    payload.lessonDate = ledgerEdit.lessonDate || null
    payload.startTime = ledgerEdit.startTime || null
    payload.endTime = ledgerEdit.endTime || null
  }
  await ledgerApi.update(ledgerEdit.id, payload)
  ElMessage.success('流水已更新，课时余额已同步')
  ledgerEditVisible.value = false
  await refreshLedgers()
}

async function removeLedger(row: any) {
  try {
    await ElMessageBox.confirm(
      '删除后会按这笔流水把课时和金额改回去。手工登记的上课记录会一起删掉。',
      '删除流水',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  await ledgerApi.remove(row.id)
  ElMessage.success('流水已删除，课时余额已同步')
  await refreshLedgers()
}
onMounted(async () => {
  loadCourses()
  await load()
})
</script>

<style scoped>
.bar { display: flex; justify-content: space-between; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.bar-right { display: flex; align-items: center; gap: 12px; }
.hint { font-size: 12px; color: var(--text-3); }
.amount { font-size: 18px; font-weight: 600; color: var(--warn-500); }
.neg { color: var(--danger-500); font-weight: 600; }
:deep(.row-empty td) { color: var(--text-muted); }
/* 资料列收紧左右留白，避免把操作列挤换行 */
.fd-students__table :deep(.el-table__cell .cell) {
  padding-left: 8px;
  padding-right: 8px;
}
/* 操作按钮强制单行，避免「更多」掉到第二行 */
.fd-students__table :deep(.fd-students__ops .cell) {
  white-space: nowrap;
}
.fd-students__table :deep(.fd-students__ops .el-button + .el-button) {
  margin-left: 8px;
}
.more-ops {
  margin-left: 6px;
  vertical-align: middle;
}
.caret {
  margin-left: 2px;
  vertical-align: -1px;
}
</style>
