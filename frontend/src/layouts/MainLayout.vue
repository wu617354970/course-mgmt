<template>
  <el-container class="shell">
    <el-aside :width="collapsed ? 'var(--sider-w-collapsed)' : 'var(--sider-w)'" class="aside">
      <div class="brand" :class="{ mini: collapsed }">
        <div class="logo">
          <el-icon :size="18"><School /></el-icon>
        </div>
        <div v-if="!collapsed" class="brand-text">
          <div class="name">课程管理</div>
          <div class="sub">{{ roleText }}工作台</div>
        </div>
      </div>

      <el-menu
        :default-active="$route.path"
        router
        :collapse="collapsed"
        :collapse-transition="false"
        class="menu"
        background-color="transparent"
        text-color="#cfd8e3"
        active-text-color="#ffffff"
      >
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
          <el-icon><component :is="m.icon" /></el-icon>
          <template #title>{{ m.title }}</template>
        </el-menu-item>
      </el-menu>

      <button
        class="collapse"
        type="button"
        :aria-label="collapsed ? '展开侧栏' : '收起侧栏'"
        @click="collapsed = !collapsed"
      >
        <el-icon :size="16"><component :is="collapsed ? Expand : Fold" /></el-icon>
      </button>
    </el-aside>

    <el-container class="right">
      <el-header class="header">
        <div class="crumbs">
          <button
            class="fold-btn"
            type="button"
            :aria-label="collapsed ? '展开侧栏' : '收起侧栏'"
            @click="collapsed = !collapsed"
          >
            <el-icon :size="16"><component :is="collapsed ? Expand : Fold" /></el-icon>
          </button>
          <span class="crumb-root">{{ roleText }}</span>
          <template v-if="isDetail">
            <span class="sep">/</span>
            <span class="crumb-cur">{{ currentTitle }}</span>
          </template>
        </div>
        <div class="user">
          <div class="avatar">{{ avatarChar }}</div>
          <el-tag size="small" class="role-tag">{{ roleText }}</el-tag>
          <span v-if="auth.displayName && auth.displayName !== roleText" class="uname">{{ auth.displayName }}</span>
          <el-button link type="primary" @click="onLogout">退出</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Calendar,
  Checked,
  Collection,
  DataBoard,
  DocumentChecked,
  Expand,
  Fold,
  HomeFilled,
  OfficeBuilding,
  Odometer,
  School,
  Tickets,
  TrendCharts,
  UserFilled
} from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const collapsed = ref(false)

// 菜单文案保持不变（e2e 依赖菜单项文本与数量），只补图标
const ADMIN_MENUS = [
  { path: '/admin/dashboard', title: '首页看板', icon: Odometer },
  { path: '/admin/course-types', title: '上课类型', icon: Collection },
  { path: '/admin/teachers', title: '老师管理', icon: UserFilled },
  { path: '/admin/students', title: '学员管理', icon: UserFilled },
  { path: '/admin/classes', title: '班级管理', icon: OfficeBuilding },
  { path: '/admin/lessons', title: '排课管理', icon: Calendar },
  { path: '/admin/attendance', title: '代点名', icon: Checked },
  { path: '/admin/leaves', title: '请假审批', icon: DocumentChecked },
  { path: '/admin/stats', title: '统计看板', icon: TrendCharts }
]
const TEACHER_MENUS = [
  { path: '/teacher/dashboard', title: '我的首页', icon: DataBoard },
  { path: '/teacher/lessons', title: '我的课表', icon: Calendar },
  { path: '/teacher/leaves', title: '请假审批', icon: DocumentChecked },
  { path: '/teacher/students', title: '本班学员', icon: UserFilled }
]
const STUDENT_MENUS = [
  { path: '/student/dashboard', title: '我的首页', icon: HomeFilled },
  { path: '/student/profile', title: '我的档案与日历', icon: Calendar },
  { path: '/student/lessons', title: '我的课表', icon: Tickets },
  { path: '/student/leaves', title: '我的请假', icon: DocumentChecked },
  { path: '/student/ledgers', title: '课时流水', icon: Collection },
  { path: '/student/stats', title: '我的统计', icon: TrendCharts }
]

const menus = computed(() =>
  auth.role === 'ADMIN' ? ADMIN_MENUS : auth.role === 'TEACHER' ? TEACHER_MENUS : STUDENT_MENUS
)
const roleText = computed(() =>
  auth.role === 'ADMIN' ? '管理员' : auth.role === 'TEACHER' ? '老师' : '学员'
)
const avatarChar = computed(() => (auth.displayName || roleText.value || 'U').slice(0, 1))

const hit = computed(() => menus.value.find((m) => route.path.startsWith(m.path)))
const currentTitle = computed(() => (hit.value ? hit.value.title : '首页'))
const isDetail = computed(() => {
  // 菜单路径之外的更深路径（如 /admin/students/1）视为详情页
  if (!hit.value) return false
  const rest = route.path.slice(hit.value.path.length)
  return rest.length > 1
})

function onLogout() {
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.shell {
  height: 100vh;
}
.aside {
  background: var(--bg-sider);
  display: flex;
  flex-direction: column;
  transition: width var(--dur) var(--ease);
  overflow: hidden;
}

/* ---------- 品牌区 ---------- */
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 16px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}
.brand.mini {
  justify-content: center;
  padding: 18px 8px 16px;
}
.logo {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: linear-gradient(135deg, var(--brand-400), var(--brand-600));
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(47, 111, 237, 0.35);
  flex: 0 0 auto;
}
.brand-text {
  min-width: 0;
}
.name {
  color: #fff;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  letter-spacing: 0.02em;
  line-height: 1.2;
}
.sub {
  color: #7e8ba3;
  font-size: var(--fs-xs);
  margin-top: 2px;
}

/* ---------- 菜单 ---------- */
.menu {
  flex: 1;
  border-right: none;
  padding: var(--sp-2) var(--sp-2) 0;
  overflow-y: auto;
}
.menu :deep(.el-menu-item) {
  height: 42px;
  line-height: 42px;
  margin-bottom: 4px;
  border-radius: var(--r-md);
  font-size: var(--fs-base);
  color: var(--ink-300);
  transition: background var(--dur-fast) var(--ease), color var(--dur-fast) var(--ease);
}
.menu :deep(.el-menu-item:hover) {
  background: var(--bg-sider-hover);
  color: #fff;
}
.menu :deep(.el-menu-item.is-active) {
  background: var(--brand-500);
  color: #fff;
  font-weight: var(--fw-medium);
  box-shadow: 0 6px 16px rgba(47, 111, 237, 0.32);
}
.menu :deep(.el-menu-item .el-icon) {
  margin-right: 10px;
  font-size: 17px;
}
.aside :deep(.el-menu--collapse) {
  width: 100%;
}
.aside :deep(.el-menu--collapse .el-menu-item) {
  padding: 0 !important;
  display: flex;
  justify-content: center;
}
.aside :deep(.el-menu--collapse .el-menu-item .el-icon) {
  margin-right: 0;
}

/* ---------- 折叠按钮 ---------- */
.collapse {
  height: 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #7e8ba3;
  cursor: pointer;
  border: 0;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  background: transparent;
  width: 100%;
  transition: color var(--dur-fast) var(--ease), background var(--dur-fast) var(--ease);
}
.collapse:hover {
  color: #fff;
  background: var(--bg-sider-hover);
}

/* ---------- 顶栏 ---------- */
.right {
  min-width: 0;
}
.header {
  height: var(--header-h);
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--border-2);
  padding: 0 var(--page-pad-x);
  position: sticky;
  top: 0;
  z-index: 10;
}
.crumbs {
  font-size: var(--fs-sm);
  color: var(--text-3);
  display: flex;
  align-items: center;
  gap: 6px;
}
.fold-btn {
  margin-right: 6px;
  color: var(--text-3);
  cursor: pointer;
  border: 0;
  background: transparent;
  padding: 4px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 32px;
  min-height: 32px;
  border-radius: var(--r-sm);
  transition: color var(--dur-fast) var(--ease);
}
.fold-btn:hover {
  color: var(--brand-500);
}
.crumb-cur {
  color: var(--text-1);
  font-weight: var(--fw-medium);
}
.sep {
  color: var(--ink-300);
}
.user {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}
.avatar {
  width: 26px;
  height: 26px;
  border-radius: var(--r-full);
  background: var(--brand-50);
  color: var(--brand-600);
  font-size: var(--fs-xs);
  font-weight: var(--fw-semibold);
  display: flex;
  align-items: center;
  justify-content: center;
}
.role-tag {
  background: var(--brand-50);
  color: var(--brand-600);
  border: none;
}
.uname {
  font-size: var(--fs-sm);
  color: var(--text-2);
}

/* ---------- 内容区 ---------- */
.main {
  background: var(--bg-page);
  padding: var(--page-pad-y) var(--page-pad-x);
  overflow-y: auto;
  min-width: 0;
}

@media (max-width: 768px) {
  .header {
    padding: 0 var(--sp-4);
  }
  .main {
    padding: var(--page-pad-y) var(--page-pad-x);
  }
  .uname {
    display: none;
  }
}
</style>
