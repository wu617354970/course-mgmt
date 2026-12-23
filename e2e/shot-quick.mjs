// 快速校验：截指定页面 + 收集浏览器控制台错误（用于改造过程中即时验收）
import { chromium } from '@playwright/test'
import fs from 'node:fs'

const BASE = 'http://127.0.0.1:5175'
const API = 'http://127.0.0.1:8082/api/v1'
const OUT = 'H:/class-manage/course-mgmt/docs/audit-shots'

const args = process.argv.slice(2)
const targets = args.length
  ? args.map((a) => {
      const [path, name] = a.split('=')
      return { path, name: name || path.replace(/[^\w]+/g, '-') }
    })
  : [
      { path: '/login', name: 'quick-login', role: null },
      { path: '/admin/dashboard', name: 'quick-admin-dashboard', role: 'admin' }
    ]

async function login(u, p) {
  const r = await fetch(API + '/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: u, password: p })
  })
  return r.json()
}

fs.mkdirSync(OUT, { recursive: true })
const browser = await chromium.launch({ channel: 'msedge', headless: true })
const errors = []

async function shoot(path, name, role) {
  const c = await browser.newContext({ viewport: { width: 1500, height: 1300 }, locale: 'zh-CN' })
  if (role) {
    const body = await login(role, role === 'admin' ? 'admin123' : role === 'teacher1' ? 'teacher123' : 'student123')
    const user = {
      userId: body.userId, username: body.username, role: body.role,
      displayName: body.displayName, teacherId: body.teacherId, studentId: body.studentId
    }
    await c.addInitScript(([tk, us]) => {
      localStorage.setItem('token', tk)
      localStorage.setItem('user', us)
    }, [body.token, JSON.stringify(user)])
  }
  const p = await c.newPage()
  p.on('console', (m) => { if (m.type() === 'error') errors.push(`[${name}] console: ${m.text().slice(0, 300)}`) })
  p.on('pageerror', (e) => errors.push(`[${name}] pageerror: ${String(e).slice(0, 300)}`))
  await p.goto(BASE + '/#' + path, { waitUntil: 'networkidle' })
  await p.waitForTimeout(1200)
  await p.screenshot({ path: `${OUT}/${name}.png`, fullPage: true })
  const txt = (await p.locator('body').innerText().catch(() => '')).slice(0, 120).replace(/\n/g, ' | ')
  console.log(`OK ${name.padEnd(28)} ${txt}`)
  await c.close()
}

for (const t of targets) {
  const role = t.role !== undefined ? t.role : (t.path.startsWith('/admin') ? 'admin' : t.path.startsWith('/teacher') ? 'teacher1' : t.path.startsWith('/student') ? 'student1' : null)
  await shoot(t.path, t.name, role)
}

await browser.close()
if (errors.length) {
  console.log('\n=== 浏览器错误 ===')
  for (const e of [...new Set(errors)]) console.log('  ' + e)
} else {
  console.log('\n无控制台错误')
}
