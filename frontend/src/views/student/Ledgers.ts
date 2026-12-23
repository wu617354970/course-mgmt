/**
 * @file Ledgers.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 学员课时流水：展示课程类型和上课日期，并按充值消耗筛选
 * @updateTime 2026-12-23
 */
import { computed, defineComponent, onMounted, ref } from 'vue'
import { Tickets } from '@element-plus/icons-vue'
import { ledgerApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'

export default defineComponent({
  name: 'StudentLedgers',
  components: { PageHeader, StatusTag, EmptyState },
  setup() {
    const rows = ref<any[]>([])
    const filter = ref<'ALL' | 'IN' | 'OUT'>('ALL')

    const shown = computed(() => {
      const list = rows.value || []
      if (filter.value === 'ALL') {
        return list
      }
      return list.filter((r) => (filter.value === 'IN' ? Number(r.changeHours) > 0 : Number(r.changeHours) < 0))
    })

    /** 后端 createdAt 是 LocalDateTime，序列化为 2026-10-14T15:02:52 → 显示成 2026-10-14 15:02 */
    function formatTime(v: string) {
      if (!v) {
        return '-'
      }
      return String(v).replace('T', ' ').slice(0, 16)
    }

    onMounted(async () => {
      rows.value = ((await ledgerApi.list({ offset: 0, limit: 200 })) as any).data
    })

    return {
      rows,
      filter,
      shown,
      formatTime,
      Tickets
    }
  }
})
