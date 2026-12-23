/**
 * @file Lessons.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 学员我的课表：按日期、类型、班级、老师筛选课次
 * @updateTime 2026-12-23
 */
import { defineComponent, onMounted, reactive, ref } from 'vue'
import { lessonApi, studentApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import { useAuthStore } from '../../stores/auth'
import { lessonStatusLabel, lessonStatusTagType } from '../../utils/labels'
import { teacherLabel } from '../../utils/teacher'

export default defineComponent({
  name: 'StudentLessons',
  components: { PageHeader },
  setup() {
    const user = useAuthStore()
    const rows = ref<any[]>([])
    const range = ref<any>(null)
    const clazzes = ref<any[]>([])
    const courseTypes = ref<any[]>([])
    const teachers = ref<any[]>([])
    const filter = reactive<any>({ courseTypeId: null, clazzId: null, teacherId: null })

    /** 时间显示统一成 HH:mm */
    const hm = (t: any) => (t ? String(t).slice(0, 5) : '')

    /** 把班级、类型、老师写入下拉，已有项不重复追加 */
    function upsertOption(list: any[], item: any, key: string) {
      if (!item || item[key] == null) {
        return
      }
      if (!list.some((x) => x[key] === item[key])) {
        list.push(item)
      }
    }

    /** 从学员在班班级抽出筛选项，避免学员去调管理端接口 */
    function buildFilterOptions(list: any[]) {
      for (const c of list || []) {
        upsertOption(clazzes.value, { clazzId: c.clazzId, clazzName: c.clazzName }, 'clazzId')
        upsertOption(courseTypes.value, { id: c.courseTypeId, name: c.courseTypeName }, 'id')
        upsertOption(
          teachers.value,
          { id: c.teacherId, name: c.teacherName, company: c.teacherCompany },
          'id'
        )
      }
    }

    /** 历史课次可能来自已离班班级，补进下拉以免筛不到 */
    function mergeLessonOptions(list: any[]) {
      for (const row of list || []) {
        upsertOption(clazzes.value, { clazzId: row.clazzId, clazzName: row.clazzName }, 'clazzId')
        upsertOption(courseTypes.value, { id: row.courseTypeId, name: row.courseTypeName }, 'id')
        upsertOption(
          teachers.value,
          { id: row.teacherId, name: row.teacherName, company: row.teacherCompany },
          'id'
        )
      }
    }

    async function load() {
      const params: any = { offset: 0, limit: 200 }
      if (range.value) {
        params.from = range.value[0]
        params.to = range.value[1]
      }
      if (filter.courseTypeId) {
        params.courseTypeId = filter.courseTypeId
      }
      if (filter.clazzId) {
        params.clazzId = filter.clazzId
      }
      if (filter.teacherId) {
        params.teacherId = filter.teacherId
      }
      rows.value = ((await lessonApi.my(params)) as any).data
    }

    onMounted(async () => {
      const sid = user.studentId
      if (sid) {
        buildFilterOptions((await studentApi.classes(sid)) as any)
      }
      const all = ((await lessonApi.my({ offset: 0, limit: 200 })) as any).data || []
      mergeLessonOptions(all)
      await load()
    })

    return {
      rows,
      range,
      clazzes,
      courseTypes,
      teachers,
      filter,
      hm,
      teacherLabel,
      lessonStatusLabel,
      lessonStatusTagType,
      load
    }
  }
})
