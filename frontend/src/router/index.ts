import { createRouter, createWebHashHistory } from 'vue-router'
import MainLayout from '../layouts/MainLayout.vue'

const routes: any[] = [
  { path: '/login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: '', redirect: '/admin/dashboard' },
      // 管理员
      { path: 'admin/dashboard', component: () => import('../views/admin/Dashboard.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/course-types', component: () => import('../views/admin/CourseTypes.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/teachers', component: () => import('../views/admin/Teachers.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/students', component: () => import('../views/admin/Students.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/students/:id', component: () => import('../views/shared/StudentDetail.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/classes', component: () => import('../views/admin/Classes.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/lessons', component: () => import('../views/admin/Lessons.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/attendance', component: () => import('../views/admin/Attendance.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/leaves', component: () => import('../views/admin/Leaves.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/stats', component: () => import('../views/admin/Stats.vue'), meta: { roles: ['ADMIN'] } },
      // 老师
      { path: 'teacher/dashboard', component: () => import('../views/teacher/Dashboard.vue'), meta: { roles: ['TEACHER'] } },
      { path: 'teacher/lessons', component: () => import('../views/teacher/Lessons.vue'), meta: { roles: ['TEACHER'] } },
      { path: 'teacher/lessons/:id/attend', component: () => import('../views/teacher/Attend.vue'), meta: { roles: ['TEACHER', 'ADMIN'] } },
      { path: 'teacher/leaves', component: () => import('../views/teacher/Leaves.vue'), meta: { roles: ['TEACHER'] } },
      { path: 'teacher/students', component: () => import('../views/teacher/Students.vue'), meta: { roles: ['TEACHER'] } },
      { path: 'teacher/students/:id', component: () => import('../views/shared/StudentDetail.vue'), meta: { roles: ['TEACHER'] } },
      // 学员
      { path: 'student/dashboard', component: () => import('../views/student/Dashboard.vue'), meta: { roles: ['STUDENT'] } },
      { path: 'student/profile', component: () => import('../views/shared/StudentDetail.vue'), meta: { roles: ['STUDENT'] } },
      { path: 'student/lessons', component: () => import('../views/student/Lessons.vue'), meta: { roles: ['STUDENT'] } },
      { path: 'student/leaves', component: () => import('../views/student/Leaves.vue'), meta: { roles: ['STUDENT'] } },
      { path: 'student/ledgers', component: () => import('../views/student/Ledgers.vue'), meta: { roles: ['STUDENT'] } },
      { path: 'student/stats', component: () => import('../views/student/Stats.vue'), meta: { roles: ['STUDENT'] } }
    ]
  }
]

const router = createRouter({ history: createWebHashHistory(), routes })

const homeOf = (role: string) =>
  role === 'ADMIN' ? '/admin/dashboard' : role === 'TEACHER' ? '/teacher/dashboard' : '/student/dashboard'

router.beforeEach((to) => {
  if (to.meta.public) return true
  const token = localStorage.getItem('token')
  if (!token) return '/login'
  const user = JSON.parse(localStorage.getItem('user') || 'null')
  const roles = to.meta.roles as string[] | undefined
  if (roles && user && roles.indexOf(user.role) < 0) return homeOf(user.role)
  return true
})

export default router
