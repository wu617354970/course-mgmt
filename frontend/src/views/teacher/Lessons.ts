/**
 * @file Lessons.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 老师我的课表：按日期、类型、班级筛选自己授课的课次
 * @updateTime 2026-12-23
 */
import { defineComponent, onMounted, reactive, ref } from 'vue'
import { clazzApi, lessonApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import { lessonStatusLabel, lessonStatusTagType } from '../../utils/labels'

export default defineComponent({
  name: 'TeacherLessons',
  components: { PageHeader },
  setup() {
    const rows = ref<any[]>([])
    const range = ref<any>(null)
    const clazzes = ref<any[]>([])
    const courseTypes = ref<any[]>([])
    const filter = reactive<any>({ courseTypeId: null, clazzId: null })

    /** 时间显示统一成 HH:mm */
    const hm = (t: any) => (t ? String(t).slice(0, 5) : '')

    /** 下拉去重追加 */
    function upsertOption(list: any[], item: any, key: string) {
      if (!item || item[key] == null) {
        return
      }
      if (!list.some((x) => x[key] === item[key])) {
        list.push(item)
      }
    }

    /** 从老师班级和课次里抽出类型、班级选项 */
    function mergeOptions(clazzList: any[], lessonList: any[]) {
      for (const c of clazzList || []) {
        upsertOption(clazzes.value, { clazzId: c.id, clazzName: c.name }, 'clazzId')
        if (c.courseTypeName) {
          upsertOption(courseTypes.value, { id: c.courseTypeId, name: c.courseTypeName }, 'id')
        }
      }
      for (const row of lessonList || []) {
        upsertOption(clazzes.value, { clazzId: row.clazzId, clazzName: row.clazzName }, 'clazzId')
        upsertOption(courseTypes.value, { id: row.courseTypeId, name: row.courseTypeName }, 'id')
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
      rows.value = ((await lessonApi.my(params)) as any).data
    }

    onMounted(async () => {
      const clazzPage: any = await clazzApi.list({ offset: 0, limit: 200 })
      const all = ((await lessonApi.my({ offset: 0, limit: 200 })) as any).data || []
      mergeOptions(clazzPage.data || [], all)
      await load()
    })

    return {
      rows,
      range,
      clazzes,
      courseTypes,
      filter,
      hm,
      lessonStatusLabel,
      lessonStatusTagType,
      load
    }
  }
})
