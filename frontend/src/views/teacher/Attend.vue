<template>
  <div class="page fd-page attend">
    <PageHeader :title="pageTitle" :subtitle="subtitle">
      <StatusTag v-if="lesson.status" kind="lesson" :code="lesson.status" />
    </PageHeader>

    <el-alert v-if="warnings.length" type="warning" :closable="false" class="warn">
      <div v-for="w in warnings" :key="w.studentId">学员 {{ w.studentId }}：{{ w.message }}</div>
    </el-alert>

    <el-card>
      <template #header>
        <div class="row-between">
          <span>应到名单</span>
          <div class="row">
            <span class="progress">
              已点 <b class="num">{{ markedCount }}</b> / {{ roster.length }}
            </span>
            <el-button size="small" :icon="Select" @click="allPresent">全部到课</el-button>
          </div>
        </div>
      </template>

      <template v-if="roster.length">
        <el-table :data="roster">
          <el-table-column prop="studentId" label="ID" width="70" />
          <el-table-column prop="name" label="姓名" width="130" />
          <el-table-column label="本科剩余课时" width="160">
            <template #default="{ row }">
              <StatusTag kind="hours" :hours="row.remainHours" :threshold="4" />
            </template>
          </el-table-column>
          <el-table-column label="请假" width="110">
            <template #default="{ row }">
              <StatusTag v-if="row.leaveStatus" kind="leave" code="APPROVED" />
              <span v-else class="dash">—</span>
            </template>
          </el-table-column>
          <el-table-column label="考勤">
            <template #default="{ row }">
              <!-- 已通过请假的学员只展示请假，不允许点名直接改 -->
              <StatusTag v-if="row._status === 'LEAVE'" kind="attend" code="LEAVE" />
              <el-radio-group v-else v-model="row._status" class="seg">
                <el-radio label="PRESENT">到课</el-radio>
                <el-radio label="ABSENT">缺勤</el-radio>
              </el-radio-group>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <EmptyState v-else :icon="User" title="这节课没有应到学员" desc="检查班级是否已加学员，或该时段学员尚未入班。" />
    </el-card>

    <div class="submit-bar">
      <div class="tip">
        点名后按「本科剩余课时」扣减，重复提交不会重复扣；改判与取消都会写冲正流水。
      </div>
      <div class="acts">
        <el-button @click="$router.push('/teacher/lessons')">返回课表</el-button>
        <el-button type="primary" :loading="loading" :disabled="!roster.length" @click="submit">提交点名</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Select, User } from '@element-plus/icons-vue'
import { clazzApi, lessonApi } from '../../api'
import PageHeader from '../../components/PageHeader.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const lesson = ref<any>({})
const clazzName = ref('')
const roster = ref<any[]>([])
const warnings = ref<any[]>([])
const loading = ref(false)
const id = Number(route.params.id)

const pageTitle = computed(() => (clazzName.value ? `点名 · ${clazzName.value}` : '点名'))
const subtitle = computed(() => {
  const l = lesson.value
  if (!l.lessonDate) return ''
  const company = l.teacherCompany ? ` · ${l.teacherCompany}` : ''
  return `${l.lessonDate} ${short(l.startTime)}–${short(l.endTime)}${company}`
})
const markedCount = computed(() => roster.value.filter((r) => r.attendanceStatus).length)

function short(t: string) {
  return t ? t.slice(0, 5) : ''
}

async function load() {
  lesson.value = await lessonApi.get(id)
  if (lesson.value?.clazzId) {
    try {
      const res: any = await clazzApi.list({ offset: 0, limit: 100 })
      const hit = (res.data || []).find((c: any) => c.id === lesson.value.clazzId)
      clazzName.value = hit?.name || ''
    } catch {
      clazzName.value = ''
    }
  }
  const data: any = await lessonApi.roster(id)
  roster.value = data.map((r: any) => ({
    ...r,
    _status: r.attendanceStatus === 'LEAVE' || r.leaveStatus ? 'LEAVE' : (r.attendanceStatus || 'PRESENT')
  }))
}

function allPresent() {
  roster.value.forEach((r) => {
    if (r._status !== 'LEAVE') r._status = 'PRESENT'
  })
  ElMessage.success('已把全部学员标记为到课')
}

async function submit() {
  loading.value = true
  try {
    const items = roster.value.map((r) => ({ studentId: r.studentId, status: r._status }))
    const res: any = await lessonApi.attendance(id, { items })
    warnings.value = res.warning || []
    if (warnings.value.length) {
      ElMessage.warning('点名成功，存在余额不足警告')
    } else {
      ElMessage.success('点名成功')
      router.push('/teacher/lessons')
    }
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.attend {
  padding-bottom: calc(var(--sp-10) + 64px);
}
.warn {
  margin-bottom: 0;
}
.progress {
  font-size: var(--fs-sm);
  color: var(--text-3);
}
.progress b {
  color: var(--text-1);
  font-size: var(--fs-md);
}
.dash {
  color: var(--text-muted);
}

/* ---------- 三态选择：把 radio 做成大号分段按钮（保留 .el-radio / .is-checked 结构） ---------- */
.seg :deep(.el-radio) {
  margin-right: 8px;
  padding: 7px 16px;
  height: 36px;
  border: 1px solid var(--border-1);
  border-radius: var(--r-md);
  background: var(--white);
  transition: all var(--dur-fast) var(--ease);
}
.seg :deep(.el-radio:hover) {
  border-color: var(--brand-300);
  background: var(--brand-50);
}
.seg :deep(.el-radio.is-checked) {
  border-color: var(--brand-500);
  background: var(--brand-50);
  box-shadow: 0 2px 8px rgba(47, 111, 237, 0.16);
}
.seg :deep(.el-radio__input) {
  display: none; /* 隐藏小圆点，靠底色+边框表达选中 */
}
.seg :deep(.el-radio__label) {
  padding-left: 0;
  font-size: var(--fs-base);
  color: var(--text-2);
  font-weight: var(--fw-medium);
}
.seg :deep(.el-radio.is-checked .el-radio__label) {
  color: var(--brand-600);
  font-weight: var(--fw-semibold);
}

/* ---------- 吸底操作栏 ---------- */
.submit-bar {
  position: sticky;
  bottom: 0;
  margin-top: var(--sp-4);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-4);
  padding: var(--sp-3) var(--sp-5);
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border: 1px solid var(--border-2);
  border-radius: var(--r-lg);
  box-shadow: var(--sh-md);
}
.tip {
  font-size: var(--fs-xs);
  color: var(--text-3);
  line-height: 1.6;
}
.acts {
  display: flex;
  gap: var(--sp-2);
  flex: 0 0 auto;
}
</style>
