// 设计审计用：登录三种角色，遍历全站页面截图（只读，不修改任何业务数据）
// 关键点：每个角色用独立 context + addInitScript 注入登录态，保证 Pinia store 随文档重建，
//        否则会出现「上一个角色的侧栏 + 当前角色的页面」混合态。
import { chromium } from '@playwright/test'
import fs from 'node:fs'

const BASE = 'http://127.0.0.1:5175'
const API = 'http://127.0.0.1:8082/api/v1'
const OUT = 'H:/class-manage/course-mgmt/docs/ui-after'

async function login(username, password) {
  const r = await fetch(API + '/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  })
  if (!r.ok) throw new Error('登录失败 ' + username + ' ' + r.status)
  return r.json()
}

async function firstTeacherLessonId() {
  const admin = await login('admin', 'admin123')
  const r = await fetch(API + '/lessons?offset=0&limit=50', {
    headers: { Authorization: 'Bearer ' + admin.token }
  })
  const page = await r.json()
  const list = page.data || page
  const l = list.find(x => x.teacherId === 1) || list[0]
  return l ? l.id : 1
}

const PAGES = {
  admin: [
    ['/admin/dashboard', 'admin-01-dashboard'],
    ['/admin/course-types', 'admin-02-course-types'],
    ['/admin/teachers', 'admin-03-teachers'],
    ['/admin/students', 'admin-04-students'],
    ['/admin/students/1', 'admin-05-student-detail'],
    ['/admin/classes', 'admin-06-classes'],
    ['/admin/lessons', 'admin-07-lessons'],
    ['/admin/attendance', 'admin-08-attendance'],
    ['/admin/leaves', 'admin-09-leaves'],
    ['/admin/stats', 'admin-10-stats']
  ],
  teacher1: [
    ['/teacher/dashboard', 'teacher-01-dashboard'],
    ['/teacher/lessons', 'teacher-02-lessons'],
    ['/teacher/students', 'teacher-03-students'],
    ['/teacher/students/1', 'teacher-04-student-detail'],
    ['/teacher/leaves', 'teacher-05-leaves']
  ],
  student1: [
    ['/student/dashboard', 'student-01-dashboard'],
    ['/student/profile', 'student-02-profile'],
    ['/student/lessons', 'student-03-lessons'],
    ['/student/leaves', 'student-04-leaves'],
    ['/student/ledgers', 'student-05-ledgers'],
    ['/student/stats', 'student-06-stats']
  ]
}

const ACCOUNTS = {
  admin: ['admin', 'admin123'],
  teacher1: ['teacher1', 'teacher123'],
  student1: ['student1', 'student123']
}

fs.mkdirSync(OUT, { recursive: true })
const browser = await chromium.launch({ channel: 'msedge', headless: true })
const VP = { viewport: { width: 1500, height: 1300 }, locale: 'zh-CN', timezoneId: 'Asia/Shanghai' }

// 登录页（未登录）
{
  const c = await browser.newContext(VP)
  const p = await c.newPage()
  await p.goto(BASE + '/#/login', { waitUntil: 'networkidle' })
  await p.waitForTimeout(800)
  await p.screenshot({ path: `${OUT}/00-login.png`, fullPage: true })
  console.log('OK 00-login')
  await c.close()
}

const attendLessonId = await firstTeacherLessonId()
console.log('老师点名课次 id =', attendLessonId)

for (const [role, list] of Object.entries(PAGES)) {
  const body = await login(...ACCOUNTS[role])
  const user = {
    userId: body.userId, username: body.username, role: body.role,
    displayName: body.displayName, teacherId: body.teacherId, studentId: body.studentId
  }
  const c = await browser.newContext(VP)
  await c.addInitScript(([tk, us]) => {
    localStorage.setItem('token', tk)
    localStorage.setItem('user', us)
  }, [body.token, JSON.stringify(user)])
  const p = await c.newPage()

  const targets = [...list]
  if (role === 'teacher1') targets.push([`/teacher/lessons/${attendLessonId}/attend`, 'teacher-06-attend'])

  for (const [path, name] of targets) {
    await p.goto(BASE + '/#' + path, { waitUntil: 'networkidle' })
    await p.waitForTimeout(1100)
    await p.screenshot({ path: `${OUT}/${name}.png`, fullPage: true })
    const info = await p.evaluate(() => ({
      menu: [...document.querySelectorAll('.el-menu-item, .menu-item')].map(e => e.textContent.trim()).join('/'),
      url: location.hash
    }))
    console.log(`OK ${name.padEnd(24)} ${info.url.padEnd(30)} 菜单:${info.menu.slice(0, 60)}`)
  }
  await c.close()
}

await browser.close()
console.log('全部截图完成 →', OUT)
