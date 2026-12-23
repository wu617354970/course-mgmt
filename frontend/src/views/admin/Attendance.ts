/**
 * @file Attendance.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 管理员代点名：按时间、班级、老师、所属公司、状态筛选课次并分页
 * @updateTime 2026-12-23
 */
import { defineComponent, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { clazzApi, lessonApi, teacherApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import { LESSON_STATUS_OPTIONS, lessonStatusLabel, lessonStatusTagType } from '../../utils/labels'
import { teacherLabel } from '../../utils/teacher'

export default defineComponent({
  name: 'AdminAttendance',
  components: { PageHeader },
  setup() {
    const rows = ref<any[]>([])
    const roster = ref<any[]>([])
    const warnings = ref<any[]>([])
    const markVisible = ref(false)
    const current = ref<any>(null)
    const range = ref<any>(null)
    const clazzes = ref<any[]>([])
    const teachers = ref<any[]>([])
    const companies = ref<string[]>([])
    const filter = reactive<any>({ clazzId: null, teacherId: null, company: null, status: null })
    const page = reactive({ offset: 0, limit: 15, total: 0 })

    /** 时间显示统一成 HH:mm */
    const hm = (t: any) => (t ? String(t).slice(0, 5) : '')

    async function load() {
      const params: any = { offset: page.offset, limit: page.limit }
      if (range.value) {
        params.from = range.value[0]
        params.to = range.value[1]
      }
      if (filter.clazzId) {
        params.clazzId = filter.clazzId
      }
      if (filter.teacherId) {
        params.teacherId = filter.teacherId
      }
      if (filter.company) {
        params.company = filter.company
      }
      if (filter.status) {
        params.status = filter.status
      }
      const res: any = await lessonApi.list(params)
      rows.value = res.data || []
      page.total = res.total || 0
    }

    function onSearch() {
      page.offset = 0
      load()
    }

    function onPageChange(p: number) {
      page.offset = (p - 1) * page.limit
      load()
    }

    function onSizeChange(size: number) {
      page.limit = size
      page.offset = 0
      load()
    }

    async function openMark(row: any) {
      current.value = row
      warnings.value = []
      const data: any = await lessonApi.roster(row.id)
      roster.value = data.map((r: any) => ({
        ...r,
        _status: r.attendanceStatus === 'LEAVE' || r.leaveStatus ? 'LEAVE' : r.attendanceStatus || 'PRESENT'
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

    onMounted(async () => {
      clazzes.value = ((await clazzApi.list({ offset: 0, limit: 200 })) as any).data || []
      const teacherRows = ((await teacherApi.list({ offset: 0, limit: 200 })) as any).data || []
      teachers.value = teacherRows
      const companySet: Record<string, boolean> = {}
      for (const t of teacherRows) {
        if (t.company && !companySet[t.company]) {
          companySet[t.company] = true
          companies.value.push(t.company)
        }
      }
      await load()
    })

    return {
      rows,
      roster,
      warnings,
      markVisible,
      current,
      range,
      clazzes,
      teachers,
      companies,
      filter,
      page,
      LESSON_STATUS_OPTIONS,
      hm,
      teacherLabel,
      lessonStatusLabel,
      lessonStatusTagType,
      onSearch,
      onPageChange,
      onSizeChange,
      openMark,
      submit
    }
  }
})
