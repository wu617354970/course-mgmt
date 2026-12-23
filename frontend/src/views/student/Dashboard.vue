<template>
  <div class="page fd-page">
    <!-- 问候区 -->
    <section class="hello">
      <div class="hello-left">
        <div class="avatar">{{ who.slice(0, 1) }}</div>
        <div>
          <h1 class="hi">{{ who }}，欢迎回来</h1>
          <p class="hi-sub">
            <template v-if="nextLesson">
              下次上课：{{ nextLesson.lessonDate }} {{ shortTime(nextLesson.startTime) }} · {{ nextLesson.clazzName }} · {{ teacherLabel(nextLesson.teacherName, nextLesson.teacherCompany) }}
            </template>
            <template v-else>近期没有排课，好好休息～</template>
          </p>
        </div>
      </div>
      <div class="hello-right">
        <div class="mini">
          <div class="mini-v num">{{ d.presentCount || 0 }}</div>
          <div class="mini-k">到课次数</div>
        </div>
        <div class="divider" />
        <div class="mini">
          <div class="mini-v num">{{ d.netConsume || 0 }}</div>
          <div class="mini-k">净消耗课时</div>
        </div>
      </div>
    </section>

    <!-- 课时包 -->
    <el-card class="pkg-card-box">
      <template #header>
        <div class="row-between">
          <span>我的课时包（按课程分账）</span>
          <span class="hint">一门课一个包，各课余额独立</span>
        </div>
      </template>

      <div v-if="packages.length" class="pkg-grid">
        <div v-for="p in packages" :key="p.courseTypeId" class="pkg">
          <HoursRing
            :value="Number(p.remainHours) || 0"
            :total="Number(p.totalHours) || Number(p.remainHours) || 1"
            label="剩余课时"
            :tone="Number(p.remainHours) < 4 ? 'warn' : 'teal'"
          />
          <div class="pkg-mid">
            <div class="pkg-name">{{ p.courseTypeName }}</div>
            <el-tag class="pkg-tag" :type="Number(p.remainHours) < 4 ? 'danger' : 'success'">
              {{ p.courseTypeName }} 剩 {{ p.remainHours }} 课时 · 单价 ¥{{ Number(p.avgPrice || 0).toFixed(2) }} · 折合 ¥{{ Number(p.remainAmount || 0).toFixed(2) }}
            </el-tag>
          </div>
        </div>
      </div>

      <EmptyState
        v-else
        tone="teal"
        :icon="Wallet"
        title="还没有课时包"
        desc="充值后这里会按课程分别显示余额、单价与折合金额。"
      />
    </el-card>

    <el-alert
      v-if="lowCourse"
      type="warning"
      :closable="false"
      class="low-alert"
      :title="`「${lowCourse}」剩余课时不足 4，请及时续费`"
    />

    <!-- 未来两周课表 -->
    <el-card>
      <template #header>
        <div class="row-between">
          <span>未来两周课表</span>
          <span class="hint">点右上「我的课表」看全部</span>
        </div>
      </template>
      <template v-if="upcoming.length">
        <el-table :data="upcoming">
          <el-table-column prop="lessonDate" label="日期" width="130" />
          <el-table-column label="时段" width="140">
            <template #default="{ row }">{{ shortTime(row.startTime) }}–{{ shortTime(row.endTime) }}</template>
          </el-table-column>
          <el-table-column prop="clazzName" label="班级" />
          <el-table-column label="老师" min-width="160">
            <template #default="{ row }">{{ teacherLabel(row.teacherName, row.teacherCompany) }}</template>
          </el-table-column>
          <el-table-column prop="teacherCompany" label="所属公司" min-width="120" />
          <el-table-column label="扣课时" width="100">
            <template #default="{ row }"><span class="num">{{ row.deductHours }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }"><StatusTag kind="lesson" :code="row.status" /></template>
          </el-table-column>
        </el-table>
      </template>
      <EmptyState v-else tone="teal" :icon="Calendar" title="未来两周没有排课" desc="老师排课后会出现在这里。" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Calendar, Wallet } from '@element-plus/icons-vue'
import { statsApi } from '../../api'
import { useAuthStore } from '../../stores/auth'
import HoursRing from '../../components/HoursRing.vue'
import StatusTag from '../../components/StatusTag.vue'
import EmptyState from '../../components/EmptyState.vue'
import { teacherLabel } from '../../utils/teacher'

const auth = useAuthStore()
const d = ref<any>({})
const who = computed(() => d.value.studentName || auth.displayName || '同学')
const packages = computed(() => d.value.packages || [])
const upcoming = computed(() => d.value.upcomingLessons || [])
const nextLesson = computed(() => upcoming.value.find((l: any) => l.status === 'SCHEDULED') || upcoming.value[0])
const lowCourse = computed(() => {
  const hit = packages.value.find((p: any) => Number(p.remainHours) < 4)
  return hit ? hit.courseTypeName : ''
})

/** 13:30:00 → 13:30 */
function shortTime(t: string) {
  return t ? t.slice(0, 5) : ''
}

onMounted(async () => {
  d.value = await statsApi.overview()
})
</script>

<style scoped>
/* ---------- 问候区 ---------- */
.hello {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-4);
  padding: var(--sp-6);
  border-radius: var(--r-xl);
  color: #fff;
  margin-bottom: 0;
  background:
    radial-gradient(600px 300px at 88% 10%, rgba(20, 184, 166, 0.42), transparent 62%),
    linear-gradient(120deg, #16324a 0%, #12433f 100%);
  position: relative;
  overflow: hidden;
}
.hello::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255, 255, 255, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.05) 1px, transparent 1px);
  background-size: 40px 40px;
  mask-image: radial-gradient(circle at 78% 20%, #000 35%, transparent 75%);
  pointer-events: none;
}
.hello-left {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  position: relative;
  z-index: 1;
  min-width: 0;
}
.avatar {
  width: 52px;
  height: 52px;
  border-radius: var(--r-full);
  background: rgba(255, 255, 255, 0.16);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
  flex: 0 0 auto;
}
.hi {
  margin: 0;
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
  letter-spacing: -0.01em;
}
.hi-sub {
  margin: 6px 0 0;
  font-size: var(--fs-sm);
  color: rgba(255, 255, 255, 0.72);
}
.hello-right {
  display: flex;
  align-items: center;
  gap: var(--sp-5);
  position: relative;
  z-index: 1;
  flex: 0 0 auto;
}
.mini {
  text-align: right;
}
.mini-v {
  font-size: var(--fs-2xl);
  font-weight: var(--fw-semibold);
  line-height: 1;
}
.mini-k {
  font-size: var(--fs-xs);
  color: rgba(255, 255, 255, 0.6);
  margin-top: 4px;
}
.divider {
  width: 1px;
  height: 32px;
  background: rgba(255, 255, 255, 0.16);
}

/* ---------- 课时包 ---------- */
.pkg-card-box {
  margin-bottom: 0;
}
.hint {
  font-size: var(--fs-xs);
  color: var(--text-3);
  font-weight: var(--fw-regular);
}
.pkg-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: var(--sp-4);
}
.pkg {
  display: flex;
  align-items: center;
  gap: var(--sp-4);
  padding: var(--sp-4);
  border: 1px solid var(--border-2);
  border-radius: var(--r-lg);
  background: linear-gradient(180deg, var(--white), var(--teal-50));
}
.pkg-mid {
  min-width: 0;
  flex: 1;
}
.pkg-name {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--text-1);
  margin-bottom: 8px;
}
.pkg-tag {
  height: auto;
  white-space: normal;
  line-height: 1.6;
  padding: 4px 10px;
  border-radius: var(--r-md);
  font-variant-numeric: tabular-nums;
}
.low-alert {
  margin-bottom: 0;
}

@media (max-width: 768px) {
  .hello {
    flex-direction: column;
    align-items: flex-start;
    padding: var(--sp-4);
  }
  .hello-right {
    width: 100%;
    justify-content: flex-start;
  }
  .mini {
    text-align: left;
  }
}
</style>
