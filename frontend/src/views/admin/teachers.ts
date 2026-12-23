/**
 * @file teachers.ts
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-22
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 老师管理页逻辑：查询、新增编辑（含所属公司）、开通登录账号
 * @updateTime 2026-12-22
 */

import { defineComponent, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { teacherApi } from '../../api'
import { entityStatusLabel } from '../../utils/labels'

export default defineComponent({
  name: 'AdminTeachers',
  components: { PageHeader },
  setup() {
    const rows = ref<any[]>([])
    const q = ref('')
    const visible = ref(false)
    const accVisible = ref(false)
    const form = reactive<any>({ id: null, name: '', phone: '', company: '' })
    const accForm = reactive<any>({ username: '', password: '' })
    let currentId: number | null = null

    async function load() {
      const res: any = await teacherApi.list({ q: q.value, offset: 0, limit: 100 })
      rows.value = res.data
    }

    function openCreate() {
      Object.assign(form, { id: null, name: '', phone: '', company: '' })
      visible.value = true
    }

    function openEdit(row: any) {
      Object.assign(form, {
        id: row.id,
        name: row.name,
        phone: row.phone,
        company: row.company || '',
        status: row.status
      })
      visible.value = true
    }

    async function save() {
      if (!form.name || !String(form.name).trim()) {
        ElMessage.warning('请填写老师姓名')
        return
      }
      if (!form.company || !String(form.company).trim()) {
        ElMessage.warning('请填写所属公司')
        return
      }
      if (form.id) {
        await teacherApi.patch(form.id, form)
      } else {
        await teacherApi.create(form)
      }
      ElMessage.success('已保存')
      visible.value = false
      load()
    }

    function openAccount(row: any) {
      currentId = row.id
      accForm.username = ''
      accForm.password = ''
      accVisible.value = true
    }

    async function saveAccount() {
      await teacherApi.createAccount(currentId as number, accForm)
      ElMessage.success('账号已开通')
      accVisible.value = false
    }

    onMounted(load)

    return {
      rows,
      q,
      visible,
      accVisible,
      form,
      accForm,
      entityStatusLabel,
      load,
      openCreate,
      openEdit,
      save,
      openAccount,
      saveAccount
    }
  }
})
