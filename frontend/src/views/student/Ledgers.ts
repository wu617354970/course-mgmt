/**
 * @file Ledgers.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 学员课时流水：按时间区间、课程类型、充值消耗类型查询并分页
 * @updateTime 2026-12-23
 */
import { defineComponent, onMounted, reactive, ref } from 'vue'
import { ledgerApi, studentApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import { useAuthStore } from '../../stores/auth'

export default defineComponent({
  name: 'StudentLedgers',
  components: { PageHeader, StatusTag },
  setup() {
    const user = useAuthStore()
    const rows = ref<any[]>([])
    const range = ref<any>(null)
    const courseTypes = ref<any[]>([])
    const filter = reactive<any>({ courseTypeId: null, type: null })
    const page = reactive({ offset: 0, limit: 15, total: 0 })
    const typeOptions = [
      { value: 'TOP_UP', label: '充值' },
      { value: 'CONSUME', label: '消耗' },
      { value: 'REVERSAL', label: '冲正' },
      { value: 'ADJUST', label: '调账' },
      { value: 'REFUND', label: '退费' }
    ]

    /** 后端 createdAt 是 LocalDateTime，序列化为 2026-10-14T15:02:52 → 显示成 2026-10-14 15:02 */
    function formatTime(v: string) {
      if (!v) {
        return '-'
      }
      return String(v).replace('T', ' ').slice(0, 16)
    }

    async function load() {
      const params: any = { offset: page.offset, limit: page.limit }
      if (range.value) {
        params.from = range.value[0]
        params.to = range.value[1]
      }
      if (filter.courseTypeId) {
        params.courseTypeId = filter.courseTypeId
      }
      if (filter.type) {
        params.type = filter.type
      }
      const res: any = await ledgerApi.list(params)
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

    onMounted(async () => {
      const sid = user.studentId
      if (sid) {
        const packs: any = await studentApi.courseHours(sid)
        courseTypes.value = (packs || []).map((p: any) => ({ id: p.courseTypeId, name: p.courseTypeName }))
      }
      await load()
    })

    return {
      rows,
      range,
      courseTypes,
      filter,
      page,
      typeOptions,
      formatTime,
      onSearch,
      onPageChange,
      onSizeChange
    }
  }
})
