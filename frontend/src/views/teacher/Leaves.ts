/**
 * @file Leaves.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 老师请假审批页：只处理排给自己的课次请假
 * @updateTime 2026-12-23
 */
import { defineComponent, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { leaveApi } from '../../api'
import {
  LEAVE_STATUS_OPTIONS,
  leaveStatusLabel,
  leaveStatusTagType
} from '../../utils/labels'

export default defineComponent({
  name: 'TeacherLeaves',
  components: { PageHeader },
  setup() {
    const rows = ref<any[]>([])
    const status = ref('PENDING')

    /** 按当前状态拉取本人可审批的请假 */
    async function load() {
      const params: any = { offset: 0, limit: 200 }
      if (status.value) {
        params.status = status.value
      }
      rows.value = ((await leaveApi.list(params)) as any).data
    }

    /** 通过或驳回一条待审批请假 */
    async function act(row: any, type: 'approve' | 'reject') {
      const { value } = await ElMessageBox.prompt('审批意见（可留空）', '请假审批', { inputValue: '' })
      if (type === 'approve') {
        await leaveApi.approve(row.id, { remark: value })
      } else {
        await leaveApi.reject(row.id, { remark: value })
      }
      ElMessage.success('已处理')
      load()
    }

    onMounted(load)

    return {
      rows,
      status,
      load,
      act,
      LEAVE_STATUS_OPTIONS,
      leaveStatusLabel,
      leaveStatusTagType
    }
  }
})
