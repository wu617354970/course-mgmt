<template>
  <div class="page fd-page" v-loading="loading">
    <PageHeader :title="pageTitle" :subtitle="pageSubtitle">
      <el-button @click="goBack">返回</el-button>
    </PageHeader>

    <!-- ① 档案卡 -->
    <el-card class="profile">
      <div class="profile-head">
        <div>
          <span class="name">{{ profile.name || '-' }}</span>
          <el-tag v-if="profile.status === 'DISABLED'" type="info" size="small">已停用</el-tag>
          <el-tag v-if="isLowHours" type="danger" size="small" style="margin-left: 6px">课时不足</el-tag>
        </div>
      </div>
      <el-descriptions :column="5" border size="small" style="margin-top: 12px">
        <el-descriptions-item label="学员ID">{{ profile.id || '-' }}</el-descriptions-item>
        <el-descriptions-item label="电话">{{ profile.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="累计充值（汇总）">{{ profile.totalHours ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="剩余合计">
          <span :class="{ danger: isLowHours }">{{ profile.remainHours ?? '-' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="历史出勤">
          {{ stats.attendRate == null ? '-' : stats.attendRate + '%' }}
        </el-descriptions-item>
        <el-descriptions-item label="课程余额（按课程分账）" :span="5">
          <template v-if="packages.length">
            <el-tag v-for="p in packages" :key="p.courseTypeId"
                    :type="pkgExpired(p) ? 'info' : (Number(p.remainHours) < 4 ? 'danger' : 'success')"
                    style="margin-right: 8px">
              {{ p.courseTypeName }} 剩 {{ p.remainHours }} 课时 · 单价 ¥{{ Number(p.avgPrice || 0).toFixed(2) }} · 折合 ¥{{ Number(p.remainAmount || 0).toFixed(2) }}
              <template v-if="p.expireDate">
                · {{ pkgExpired(p) ? '已于 ' + p.expireDate + ' 过期' : '至 ' + p.expireDate }}
              </template>
            </el-tag>
          </template>
          <span v-else class="footnote">该学员还没有任何课程课时包（可在「学员管理 → 充课时」按课程充值）</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- ② 课时包 / 待补课时 / 退费（D32 + D33 + D34） -->
    <el-card class="table-card">
      <template #header>
        <div class="sec-head">
          <span>课时包售后：有效期、待补课时、退费</span>
          <div v-if="auth.role === 'ADMIN'">
            <el-button size="small" type="primary" plain @click="openRefund"
                       :disabled="!packages.length">申请退费</el-button>
          </div>
        </div>
      </template>

      <el-table :data="packages" size="small" empty-text="该学员还没有课时包">
        <el-table-column prop="courseTypeName" label="课程" width="130" />
        <el-table-column label="剩余 / 累计充值" width="140">
          <template #default="{ row }">{{ row.remainHours }} / {{ row.totalHours }} 课时</template>
        </el-table-column>
        <el-table-column label="加权均价" width="100" align="right">
          <template #default="{ row }">¥{{ Number(row.avgPrice || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="剩余折合" width="110" align="right">
          <template #default="{ row }">¥{{ Number(row.remainAmount || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="到期日" width="210">
          <template #default="{ row }">
            <template v-if="row.expireDate">
              <span>{{ row.expireDate }}</span>
              <el-tag v-if="pkgExpired(row)" type="info" size="small" style="margin-left: 6px">已过期，不可扣课时</el-tag>
              <el-tag v-else-if="pkgDays(row) <= 30" type="warning" size="small" style="margin-left: 6px">
                剩 {{ pkgDays(row) }} 天
              </el-tag>
            </template>
            <span v-else class="footnote">永久有效</span>
          </template>
        </el-table-column>
        <el-table-column label="可用课时" width="100" align="right">
          <template #default="{ row }">
            <span :class="{ danger: pkgExpired(row) }">
              {{ pkgExpired(row) ? 0 : row.remainHours }}
            </span>
          </template>
        </el-table-column>
      </el-table>

      <div class="sub-head">
        <span>待补课时（请假落下的课）</span>
        <el-tag type="warning" size="small">共 {{ openMakeupHours }} 课时 · {{ openCredits.length }} 张</el-tag>
      </div>
      <el-table :data="credits" size="small" max-height="220" empty-text="没有待补课时（请假审批通过后会自动生成）">
        <el-table-column prop="courseTypeName" label="课程" width="130" />
        <el-table-column prop="sourceLessonDate" label="来源日期（请假的课）" width="170" />
        <el-table-column prop="hours" label="可补课时" width="100" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'OPEN' ? 'warning' : row.status === 'USED' ? 'success' : 'info'">
              {{ row.status === 'OPEN' ? '待补' : row.status === 'USED' ? '已补课' : '已作废' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="有效期至" width="150">
          <template #default="{ row }">
            <span v-if="row.expireDate">{{ row.expireDate }}</span>
            <span v-else class="footnote">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" />
      </el-table>

      <!-- 退费仅管理员可管、学员可看本人；老师后端会 403，故不请求也不展示，避免误显示「没有退费记录」 -->
      <template v-if="canViewRefunds">
        <div class="sub-head">
          <span>退费申请单</span>
          <el-tag type="info" size="small">申请不动账，审批才退款</el-tag>
        </div>
        <el-table :data="refunds" size="small" empty-text="没有退费记录">
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 'PENDING' ? 'warning'
                : row.status === 'APPROVED' ? 'success' : 'info'">
                {{ row.status === 'PENDING' ? '待审批' : row.status === 'APPROVED' ? '已退款' : '已驳回' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="courseTypeName" label="课程" width="130" />
          <el-table-column prop="hours" label="退课时" width="90" />
          <el-table-column label="退款金额" width="110" align="right">
            <template #default="{ row }">¥{{ Number(row.amount || 0).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column label="单价" width="90" align="right">
            <template #default="{ row }">¥{{ Number(row.unitPrice || 0).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column prop="reason" label="原因" />
          <el-table-column label="申请时间" width="150">
            <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="150" v-if="auth.role === 'ADMIN'">
            <template #default="{ row }">
              <template v-if="row.status === 'PENDING'">
                <el-button size="small" type="primary" link @click="askApprove(row)">审批退款</el-button>
                <el-button size="small" type="danger" link @click="doReject(row)">驳回</el-button>
              </template>
              <span v-else class="footnote">{{ row.approverName || '-' }}</span>
            </template>
          </el-table-column>
        </el-table>
        <div class="footnote">
          规则：<b>请假</b>不扣课时，但会生成一张待补课时凭证，补课时核销（不重复扣课时）；
          <b>过期</b>课时包不可再扣课时，但剩余课时仍可退费；
          <b>退费</b>金额 = 退课时 × 加权均价，审批需再输一次登录密码。
        </div>
      </template>
    </el-card>

    <!-- ③ 月度汇总 + 日历 -->
    <el-card class="calendar-card">
      <template #header>
        <div class="cal-head">
          <div class="month-picker">
            <el-button-group>
              <el-button :icon="ArrowLeft" @click="shiftMonth(-1)" />
              <el-button :icon="ArrowRight" @click="shiftMonth(1)" />
            </el-button-group>
            <el-date-picker v-model="month" type="month" value-format="YYYY-MM"
                            :clearable="false" style="width: 140px; margin-left: 8px"
                            @change="loadCalendar" />
          </div>
          <div class="legend">
            <span class="lg"><i class="dot present"></i>到课</span>
            <span class="lg"><i class="dot absent"></i>缺勤</span>
            <span class="lg"><i class="dot leave"></i>请假</span>
          </div>
        </div>
      </template>

      <!-- 月度汇总条 -->
      <div class="summary">
        <div class="sitem"><div class="k">本月到课</div><div class="v green">{{ summary.presentCount ?? 0 }}</div></div>
        <div class="sitem"><div class="k">本月缺勤</div><div class="v red">{{ summary.absentCount ?? 0 }}</div></div>
        <div class="sitem"><div class="k">本月请假</div><div class="v orange">{{ summary.leaveCount ?? 0 }}</div></div>
        <div class="sitem"><div class="k">上课天数</div><div class="v">{{ summary.classDays ?? 0 }}</div></div>
        <div class="sitem"><div class="k">出勤率</div>
          <div class="v">{{ summary.attendRate == null ? '-' : summary.attendRate + '%' }}</div></div>
        <div class="sitem"><div class="k">本月净消耗</div><div class="v">{{ summary.netConsume ?? 0 }}</div></div>
        <div class="sitem"><div class="k">当前余额</div>
          <div class="v" :class="{ red: Number(summary.remainHours) < 4 }">{{ summary.remainHours ?? '-' }}</div></div>
      </div>

      <!-- 日历网格（周一开头） -->
      <div class="week-head">
        <span v-for="w in WEEK" :key="w">{{ w }}</span>
      </div>
      <div class="grid">
        <div v-for="(cell, idx) in cells" :key="idx"
             class="cell" :class="{ blank: !cell.date, today: cell.isToday, has: cell.items.length > 0 }"
             @click="openDay(cell)">
          <template v-if="cell.date">
            <div class="dnum">{{ cell.day }}</div>
            <div class="chips">
              <div v-for="it in cell.items.slice(0, 2)" :key="it.lessonId"
                   class="chip" :class="cls(it.status)">
                <span class="t">{{ shortTime(it.startTime) }}</span>
                <span class="c">{{ it.clazzName }}{{ it.teacherCompany ? ' · ' + it.teacherCompany : '' }}</span>
              </div>
              <div v-if="cell.items.length > 2" class="more">+{{ cell.items.length - 2 }}</div>
            </div>
          </template>
        </div>
      </div>
      <div class="footnote">
        说明：日历只显示<b>已点名的到课 / 缺勤 / 请假</b>记录；已取消的课次与未点名的课次不计入。
      </div>
    </el-card>

    <!-- ③ 课时流水 -->
    <el-card class="table-card">
      <template #header>
        <div class="sec-head">
          <span>课时流水（最近 100 条）</span>
          <el-tag type="info" size="small">净消耗 = 消耗 − 冲正</el-tag>
        </div>
      </template>
      <el-table :data="ledgers" size="small" max-height="340" empty-text="暂无数据">
        <el-table-column label="时间" width="180">
          <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="ledgerTypeTagType(row.type)">
              {{ ledgerTypeLabel(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="courseTypeName" label="课程" width="110" />
        <el-table-column label="上课日期" width="120">
          <template #default="{ row }">{{ row.lessonDate || '-' }}</template>
        </el-table-column>
        <el-table-column prop="changeHours" label="课时变动" width="100" />
        <el-table-column prop="balanceAfter" label="变动后余额" width="110" />
        <el-table-column label="金额(元)" width="110" align="right">
          <template #default="{ row }">
            <span v-if="Number(row.amount)">{{ Number(row.amount).toFixed(2) }}</span>
            <span v-else class="footnote">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" />
      </el-table>
    </el-card>

    <!-- ④ 统计卡 -->
    <el-card class="table-card">
      <template #header>个人统计（历史累计，排除已取消课次）</template>
      <div class="summary">
        <div class="sitem"><div class="k">到课次数</div><div class="v green">{{ stats.presentCount ?? 0 }}</div></div>
        <div class="sitem"><div class="k">缺勤次数</div><div class="v red">{{ stats.absentCount ?? 0 }}</div></div>
        <div class="sitem"><div class="k">请假次数</div><div class="v orange">{{ stats.leaveCount ?? 0 }}</div></div>
        <div class="sitem"><div class="k">净消耗</div><div class="v">{{ stats.netConsume ?? 0 }}</div></div>
        <div class="sitem"><div class="k">到课率</div>
          <div class="v">{{ stats.attendRate == null ? '-' : stats.attendRate + '%' }}</div></div>
        <div class="sitem"><div class="k">请假率</div>
          <div class="v">{{ stats.leaveRate == null ? '-' : stats.leaveRate + '%' }}</div></div>
      </div>
    </el-card>

    <!-- 退费申请弹窗（D34） -->
    <el-dialog v-model="refundVisible" title="申请退费" width="480px">
      <el-form label-width="96px">
        <el-form-item label="课程">
          <el-select v-model="refundForm.courseTypeId" style="width: 100%">
            <el-option v-for="p in packages" :key="p.courseTypeId" :value="p.courseTypeId"
                       :label="p.courseTypeName + '（剩 ' + p.remainHours + ' 课时）'" />
          </el-select>
        </el-form-item>
        <el-form-item label="退课时数">
          <el-input-number v-model="refundForm.hours" :min="0.5" :step="0.5"
                           :max="Math.max(maxRefundHours, 0.5)" />
          <span class="footnote" style="margin-left: 8px">
            可退上限 {{ maxRefundHours }} 课时
            <span v-if="maxRefundHours <= 0" style="color: var(--danger-500)">（该课程包已无剩余课时）</span>
          </span>
        </el-form-item>
        <el-form-item label="预计退款">
          <span style="font-weight: 600; color: var(--danger-500)">¥{{ refundEstimate }}</span>
          <span class="footnote" style="margin-left: 8px">
            = 退课时 × 加权均价 ¥{{ Number(refundPkg.avgPrice || 0).toFixed(2) }}
          </span>
        </el-form-item>
        <el-form-item label="退费原因">
          <el-input v-model="refundForm.reason" type="textarea" :rows="3"
                    placeholder="如：学员转学 / 家长申请退剩余课时" />
        </el-form-item>
      </el-form>
      <div class="footnote">
        提交后只是<b>申请单</b>，不会扣课时；真正退款需要再在列表里点「审批退款」并输入登录密码。
      </div>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="primary" :loading="refunding" @click="submitRefund">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 当天明细弹窗 -->
    <el-dialog v-model="dayVisible" :title="dayTitle" width="560px">
      <el-table :data="dayItems" size="small" empty-text="暂无数据">
        <el-table-column label="时间" width="120">
          <template #default="{ row }">{{ shortTime(row.startTime) }}-{{ shortTime(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="clazzName" label="班级" />
        <el-table-column prop="courseTypeName" label="课程" width="110" />
        <el-table-column label="老师" min-width="150">
          <template #default="{ row }">{{ teacherLabel(row.teacherName, row.teacherCompany) }}</template>
        </el-table-column>
        <el-table-column prop="teacherCompany" label="所属公司" min-width="110" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'PRESENT' ? 'success'
              : row.status === 'ABSENT' ? 'danger' : 'warning'">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="扣课时" width="90">
          <template #default="{ row }">
            <span v-if="row.status === 'PRESENT'">{{ row.deductHours }}</span>
            <span v-else class="footnote">0</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="footnote" v-if="dayItems.length">当天合计扣课时：{{ dayDeduct }}</div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ledgerApi, refundApi, statsApi, studentApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import { useAuthStore } from '../../stores/auth'
import {
  attendStatusLabel,
  ledgerTypeLabel,
  ledgerTypeTagType
} from '../../utils/labels'
import { teacherLabel } from '../../utils/teacher'

const WEEK = ['一', '二', '三', '四', '五', '六', '日']
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const pageTitle = computed(() => (auth.role === 'STUDENT' ? '我的档案与日历' : '学员档案'))
const pageSubtitle = computed(() =>
  auth.role === 'STUDENT' ? '课时余额、出勤日历与流水都在这里' : '按课程查看课时包、出勤日历与售后记录'
)

const loading = ref(false)

/** 后端 LocalDateTime 序列化成 ISO（2026-11-09T19:08:59），表格里显示成「2026-11-09 19:08」 */
function fmtTime(v: any) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 16)
}
const profile = ref<any>({})
const summary = ref<any>({})
const stats = ref<any>({})
const ledgers = ref<any[]>([])
const dayMap = ref<Record<string, any[]>>({})
const month = ref<string>(defaultMonth())

// D33 待补课时 / D34 退费
const credits = ref<any[]>([])
const refunds = ref<any[]>([])
const refundVisible = ref(false)
const refunding = ref(false)
const refundForm = ref<any>({ courseTypeId: null, hours: 1, reason: '' })

const dayVisible = ref(false)
const dayItems = ref<any[]>([])
const dayTitle = ref('')

// 学员详情页 id：有路由参数用它，否则（学员自己看）用登录信息里的 studentId
const studentId = computed(() => {
  const id = route.params.id
  return id ? Number(id) : auth.studentId
})

const isLowHours = computed(() =>
  packages.value.some((p: any) => Number(p.remainHours) < 4)
)

const packages = computed<any[]>(() => {
  const fromSummary = summary.value.packages || []
  if (fromSummary.length) return fromSummary
  return stats.value.packages || []
})

const dayDeduct = computed(() =>
  dayItems.value.reduce((s, it) => s + (it.status === 'PRESENT' ? Number(it.deductHours || 0) : 0), 0)
)

function defaultMonth() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}
function shortTime(t: string) {
  return t ? t.slice(0, 5) : ''
}
function statusText(s: string) {
  return attendStatusLabel(s)
}

/**
 * 管理员与学员可查看退费；老师无权，不请求接口
 */
const canViewRefunds = computed(() => auth.role === 'ADMIN' || auth.role === 'STUDENT')
function cls(s: string) {
  return s === 'PRESENT' ? 'present' : s === 'ABSENT' ? 'absent' : 'leave'
}

/** 生成 6×7 网格：周一开头，前置空格，标记今天 */
const cells = computed(() => {
  const [y, m] = month.value.split('-').map(Number)
  const first = new Date(y, m - 1, 1)
  const lead = (first.getDay() + 6) % 7          // 周一=0
  const days = new Date(y, m, 0).getDate()
  const todayStr = new Date().toISOString().slice(0, 10)
  const out: any[] = []
  for (let i = 0; i < lead; i++) out.push({ date: null, items: [] })
  for (let d = 1; d <= days; d++) {
    const key = `${month.value}-${String(d).padStart(2, '0')}`
    out.push({ date: key, day: d, items: dayMap.value[key] || [], isToday: key === todayStr })
  }
  while (out.length % 7 !== 0) out.push({ date: null, items: [] })
  return out
})

async function loadCalendar() {
  if (!studentId.value) return
  loading.value = true
  try {
    const res: any = await studentApi.calendar(studentId.value, month.value)
    profile.value = res.student || {}
    summary.value = res.summary || {}
    const map: Record<string, any[]> = {}
    for (const d of res.days || []) {
      map[d.date] = d.items || []
    }
    dayMap.value = map
  } finally {
    loading.value = false
  }
}

async function loadOthers() {
  if (!studentId.value) return
  try {
    stats.value = await statsApi.student(studentId.value)
  } catch (e) {
    stats.value = {}
  }
  try {
    ledgers.value = ((await ledgerApi.list({ studentId: studentId.value, offset: 0, limit: 100 })) as any).data
  } catch (e) {
    ledgers.value = []
  }
}

function shiftMonth(delta: number) {
  const [y, m] = month.value.split('-').map(Number)
  const d = new Date(y, m - 1 + delta, 1)
  month.value = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
  loadCalendar()
}

function openDay(cell: any) {
  if (!cell.date || !cell.items.length) return
  dayItems.value = cell.items
  dayTitle.value = `${cell.date} 共 ${cell.items.length} 条记录`
  dayVisible.value = true
}

function goBack() {
  const role = auth.role
  router.push(role === 'ADMIN' ? '/admin/students' : role === 'TEACHER' ? '/teacher/students' : '/student/dashboard')
}

/* ---------------- D32 有效期 / D33 待补课时 / D34 退费 ---------------- */
const todayStr = new Date().toISOString().slice(0, 10)

function pkgExpired(p: any) {
  return !!p.expireDate && String(p.expireDate) < todayStr
}
function pkgDays(p: any) {
  if (!p.expireDate) return 9999
  const a = new Date(todayStr + 'T00:00:00').getTime()
  const b = new Date(String(p.expireDate) + 'T00:00:00').getTime()
  return Math.round((b - a) / 86400000)
}
const openCredits = computed<any[]>(() => credits.value.filter((c: any) => c.status === 'OPEN'))
const openMakeupHours = computed(() =>
  openCredits.value.reduce((s: number, c: any) => s + Number(c.hours || 0), 0)
)
const refundPkg = computed<any>(() =>
  packages.value.find((p: any) => p.courseTypeId === refundForm.value.courseTypeId) || {}
)
const maxRefundHours = computed(() => Number(refundPkg.value.remainHours || 0))
const refundEstimate = computed(() =>
  (Number(refundForm.value.hours || 0) * Number(refundPkg.value.avgPrice || 0)).toFixed(2)
)

async function loadSales() {
  if (!studentId.value) return
  try {
    credits.value = (await studentApi.makeupCredits(studentId.value)) as any
  } catch (e) {
    credits.value = []
  }
  if (!canViewRefunds.value) {
    refunds.value = []
    return
  }
  try {
    refunds.value = ((await refundApi.list({ studentId: studentId.value, offset: 0, limit: 50 })) as any).data || []
  } catch (e) {
    refunds.value = []
  }
}

function openRefund() {
  // 默认选「有余额」的课程包：包余额为 0 时不能当默认值（否则可退上限 0 < 下限 0.5，
  // el-input-number 会渲染报错，弹窗直接打不开）
  const first = packages.value.find((p: any) => Number(p.remainHours) > 0) || packages.value[0]
  refundForm.value = { courseTypeId: first ? first.courseTypeId : null, hours: 1, reason: '' }
  refundVisible.value = true
}

async function submitRefund() {
  if (!refundForm.value.courseTypeId) return ElMessage.warning('请选择要退费的课程')
  if (maxRefundHours.value <= 0) return ElMessage.warning('该课程包没有可退课时')
  if (!refundForm.value.reason || !refundForm.value.reason.trim()) {
    return ElMessage.warning('请填写退费原因')
  }
  refunding.value = true
  try {
    await studentApi.refund(studentId.value as number, {
      courseTypeId: refundForm.value.courseTypeId,
      hours: refundForm.value.hours,
      reason: refundForm.value.reason.trim()
    })
    ElMessage.success('退费申请已提交，需管理员审批（再输一次密码）后才真正退款')
    refundVisible.value = false
    await loadSales()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '提交失败')
  } finally {
    refunding.value = false
  }
}

// 审批：金额动作，审批时再输一次登录密码（二级确认）
async function askApprove(row: any) {
  try {
    const { value } = await ElMessageBox.prompt(
      `将对「${row.courseTypeName}」退 ${row.hours} 课时、退款 ¥${Number(row.amount).toFixed(2)}。\n请输入当前账号登录密码确认：`,
      '退费审批（二次确认）',
      { inputType: 'password', confirmButtonText: '确认退款', cancelButtonText: '取消' }
    )
    await refundApi.approve(row.id, { confirmPassword: value, remark: '管理员审批' })
    ElMessage.success('已退款，课时与流水已冲减')
    await loadCalendar()
    await loadOthers()
    await loadSales()
  } catch (e: any) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(e?.response?.data?.message || e?.message || '审批失败')
  }
}

async function doReject(row: any) {
  try {
    const { value } = await ElMessageBox.prompt('驳回原因（可空）', '驳回退费申请',
      { confirmButtonText: '驳回', cancelButtonText: '取消' })
    await refundApi.reject(row.id, { remark: value })
    ElMessage.success('已驳回')
    await loadSales()
  } catch (e: any) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(e?.response?.data?.message || e?.message || '驳回失败')
  }
}

onMounted(async () => {
  await loadCalendar()
  loadOthers()
  loadSales()
})
</script>

<style scoped>
.profile-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.name {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
  margin-right: var(--sp-2);
}
.danger {
  color: var(--danger-500);
  font-weight: var(--fw-semibold);
}

.calendar-card,
.table-card {
  margin-top: 0;
}
.cal-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--sp-3);
  flex-wrap: wrap;
}
.month-picker {
  display: flex;
  align-items: center;
}
.legend .lg {
  margin-left: 14px;
  font-size: var(--fs-sm);
  color: var(--text-2);
}
.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 4px;
}
.dot.present {
  background: var(--ok-500);
}
.dot.absent {
  background: var(--danger-500);
}
.dot.leave {
  background: var(--warn-500);
}

.summary {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}
.sitem {
  flex: 1;
  min-width: 110px;
  background: var(--bg-soft);
  border-radius: var(--r-md);
  padding: 8px 12px;
}
.sitem .k {
  font-size: var(--fs-xs);
  color: var(--text-3);
}
.sitem .v {
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
  margin-top: 2px;
}
.v.green {
  color: var(--ok-500);
}
.v.red {
  color: var(--danger-500);
}
.v.orange {
  color: var(--warn-500);
}

.week-head {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  background: var(--ink-50);
  border: 1px solid var(--border-1);
  border-bottom: none;
}
.week-head span {
  text-align: center;
  padding: 8px 0;
  font-size: var(--fs-sm);
  color: var(--text-2);
  font-weight: var(--fw-semibold);
}

.grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  border-left: 1px solid var(--border-1);
}
.cell {
  min-height: 92px;
  border-right: 1px solid var(--border-1);
  border-bottom: 1px solid var(--border-1);
  padding: 4px 5px;
  position: relative;
}
.cell.blank {
  background: var(--bg-soft);
}
.cell.has {
  cursor: pointer;
}
.cell.has:hover {
  background: var(--ok-50);
}
.cell.today {
  box-shadow: inset 0 0 0 2px var(--brand-500);
}
.dnum {
  font-size: var(--fs-sm);
  color: var(--text-2);
  margin-bottom: 3px;
}
.cell.today .dnum {
  color: var(--brand-500);
  font-weight: var(--fw-bold);
}

.chips {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.chip {
  font-size: 11px;
  line-height: 15px;
  padding: 0 4px;
  border-radius: 3px;
  color: #fff;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.chip.present {
  background: var(--ok-500);
}
.chip.absent {
  background: var(--danger-500);
}
.chip.leave {
  background: var(--warn-500);
}
.chip .t {
  opacity: 0.9;
  margin-right: 3px;
}
.more {
  font-size: 11px;
  color: var(--text-3);
  padding-left: 2px;
}

.footnote {
  margin-top: 10px;
  font-size: var(--fs-xs);
  color: var(--text-3);
  line-height: 1.6;
}
.sec-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--sp-2);
  flex-wrap: wrap;
}
.sub-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 16px 0 8px;
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--text-2);
}
</style>
