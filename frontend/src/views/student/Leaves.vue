<template>
  <div class="page fd-page">
  <PageHeader title="我的请假" subtitle="未点名或老师已点名的课次都可以请假，审批通过后不扣课时" />

  <div class="fd-stack">
    <el-card>
      <template #header>申请请假</template>
      <el-form :model="form" label-width="100px" style="max-width: 560px">
        <el-form-item label="请假方式">
          <el-radio-group v-model="mode">
            <el-radio label="LESSON">按课次</el-radio>
            <el-radio label="RANGE">按日期区间</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="mode === 'LESSON'" label="选择课次">
          <el-select v-model="form.lessonId" style="width: 100%" placeholder="请选择要请假的课次，已点名也可补请假">
            <el-option v-for="l in lessons" :key="l.id"
                       :label="lessonOptionLabel(l)" :value="l.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-else label="班级">
          <el-select v-model="form.clazzId" style="width: 100%" placeholder="范围请假必须选择班级">
            <el-option v-for="c in classes" :key="c.clazzId" :label="c.teacherCompany ? `${c.clazzName} · ${c.teacherCompany}` : c.clazzName" :value="c.clazzId" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="mode === 'RANGE'" label="日期区间">
          <el-date-picker
            v-model="form.range"
            class="fd-form-date"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
          />
        </el-form-item>
        <el-form-item label="事由">
          <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-button type="primary" @click="submit">提交申请</el-button>
      </el-form>
    </el-card>

    <el-card>
      <template #header>我的请假进度</template>
      <el-table :data="rows" empty-text="暂无数据">
        <el-table-column prop="clazzName" label="班级" width="120" />
        <el-table-column prop="teacherCompany" label="所属公司" width="120" />
        <el-table-column label="范围" width="260">
          <template #default="{ row }">
            {{ row.startDate }} ~ {{ row.endDate }}
            <el-tag v-if="row.lessonId" size="small" style="margin-left: 6px">课次#{{ row.lessonId }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="事由" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="leaveStatusTagType(row.status)">
              {{ leaveStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reviewRemark" label="审批意见" width="160" />
      </el-table>
    </el-card>
  </div>
  </div>
</template>

<script setup lang="ts">
import PageHeader from '../../components/PageHeader.vue'
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { leaveApi, lessonApi, studentApi } from '../../api'
import { useAuthStore } from '../../stores/auth'
import { leaveStatusLabel, leaveStatusTagType } from '../../utils/labels'

const user = useAuthStore()
const mode = ref('LESSON')
const lessons = ref<any[]>([])
const classes = ref<any[]>([])
const rows = ref<any[]>([])
const form = reactive<any>({ lessonId: null, clazzId: null, range: null, reason: '' })

/** 课次下拉同时标出已点名，方便事后补请假 */
function lessonOptionLabel(l: any) {
  const company = l.teacherCompany ? ' · ' + l.teacherCompany : ''
  const marked = l.status === 'DONE' ? ' · 已点名可补请假' : ''
  return `${l.lessonDate} ${l.startTime} ${l.clazzName}${company}${marked}`
}
async function load() {
  const all = ((await lessonApi.my({ offset: 0, limit: 200 })) as any).data || []
  // 已取消课次不能请假；已点名课次仍留给学员补请假
  lessons.value = all.filter((l: any) => l.status !== 'CANCELLED')
  rows.value = ((await leaveApi.list({ offset: 0, limit: 100 })) as any).data
  const sid = user.studentId
  classes.value = sid ? ((await studentApi.classes(sid)) as any) : []
}
async function submit() {
  if (!form.reason) {
    ElMessage.warning('请填写事由')
    return
  }
  const payload: any = { reason: form.reason }
  if (mode.value === 'LESSON') {
    if (!form.lessonId) {
      ElMessage.warning('请选择课次')
      return
    }
    payload.lessonId = form.lessonId
  } else {
    if (!form.clazzId) {
      ElMessage.warning('请选择班级')
      return
    }
    if (!form.range) {
      ElMessage.warning('请选择日期区间')
      return
    }
    payload.clazzId = form.clazzId
    payload.startDate = form.range[0]
    payload.endDate = form.range[1]
  }
  await leaveApi.submit(payload)
  ElMessage.success('已提交，等待老师审批')
  form.reason = ''
  load()
}
onMounted(load)
</script>
