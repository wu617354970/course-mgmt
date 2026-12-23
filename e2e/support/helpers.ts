import { expect, Locator, Page } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'

export type E2EState = {
  ts: string
  baseURL: string
  api: string
  adminToken: string
  studentId: number
  studentName: string
  emptyStudentId: number
  emptyStudentName: string
  mathCtId: number
  mathCtName: string
  mathCtPrice: number
  engCtId: number
  engCtName: string
  engCtPrice: number
  clazzId: number
  clazzName: string
  teacherName: string
  lessonId: number
  lessonDate: string
  studentUsername: string
  studentPassword: string
}

const STATE_FILE = path.join(__dirname, '..', '.e2e-state.json')

export function state(): E2EState {
  return JSON.parse(fs.readFileSync(STATE_FILE, 'utf8')) as E2EState
}

// ---------------- 后端交叉核对（UI 显示值必须与接口一致） ----------------
export async function apiGet(pathname: string, token?: string): Promise<any> {
  const s = state()
  const res = await fetch(s.api + pathname, {
    headers: token ? { Authorization: 'Bearer ' + token } : {}
  })
  const text = await res.text()
  if (!res.ok) throw new Error(`GET ${pathname} -> ${res.status} ${text}`)
  return text ? JSON.parse(text) : null
}

/** 读某学员的课时包（按课程 id 索引） */
export async function packagesOf(studentId: number) {
  const list = await apiGet(`/students/${studentId}/course-hours`, state().adminToken)
  const map = new Map<number, any>()
  for (const p of list) map.set(p.courseTypeId, p)
  return map
}

// ---------------- 登录 ----------------
export async function login(page: Page, username: string, password: string) {
  await page.goto('/#/login')
  await page.getByPlaceholder('admin / chelizi / wty').fill(username)
  await page.locator('input[type="password"]').fill(password)
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page.locator('.el-menu')).toBeVisible()
}

export async function loginAdmin(page: Page) {
  await login(page, 'admin', 'admin123')
}

export async function loginTeacher(page: Page) {
  await login(page, 'chelizi', '123456')
}

export async function loginStudent(page: Page) {
  const s = state()
  await login(page, s.studentUsername, s.studentPassword)
}

// ---------------- 常见操作 ----------------
/** 进入学员管理并等表格渲染完 */
export async function gotoStudentList(page: Page) {
  await page.goto('/#/admin/students')
  await expect(page.getByPlaceholder('姓名/电话')).toBeVisible()
  await expect(page.locator('.el-table__body tbody tr').first()).toBeVisible()
}

/** 在学员列表里按姓名检索 */
export async function searchStudent(page: Page, name: string) {
  await page.getByPlaceholder('姓名/电话').fill(name)
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.el-table__body tbody tr').filter({ hasText: name }).first())
    .toBeVisible()
}

type Cell = { text: string; rowspan: string | null; colspan: string | null }

/** 把表格 DOM 读成 [{cells:[...]}]，用来断言「合并单元格」这种结构信息 */
export async function readTable(page: Page): Promise<{ headers: string[]; rows: Cell[][] }> {
  return page.evaluate(() => {
    const q = (sel: string) => Array.from(document.querySelectorAll(sel)) as HTMLElement[]
    const headers = q('.el-table__header-wrapper thead th').map((th) => (th.innerText || '').trim())
    const rows = q('.el-table__body tbody tr').map((tr) =>
      (Array.from(tr.querySelectorAll('td')) as HTMLElement[]).map((td) => ({
        text: (td.innerText || '').trim().replace(/\s+/g, ' '),
        rowspan: td.getAttribute('rowspan'),
        colspan: td.getAttribute('colspan')
      }))
    )
    return { headers, rows }
  })
}

/** 当前可见弹窗（Element Plus 的 dialog 会 teleport 到 body，隐藏的也在 DOM 里） */
export function dialog(page: Page) {
  return page.locator('.el-dialog:visible').last()
}

/**
 * 按 el-form-item 的 **label 精确文本** 定位表单项。
 * 为什么不用 filter({hasText})：面包屑式的子串匹配会把「班级」同时命中
 * 「班级」「扣哪个课程包（…班级所属课程…）」「扣课时（留空 = 班级默认）」三项，
 * 触发 strict mode violation。
 */
export function formItem(scope: Locator, label: string) {
  const escaped = label.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  // 注意：filter 的 has 选项要求「相对候选元素」的定位器，
  // 所以这里必须从 page 重新起一个 .el-form-item__label 定位器，
  // 不能传 scope.locator(...)（那会变成「表单项内部含有 dialog 下的 label」，永远不成立）
  const labelLocator = scope.page().locator('.el-form-item__label')
    .filter({ hasText: new RegExp('^' + escaped + '$') })
  return scope.locator('.el-form-item').filter({ has: labelLocator })
}

/** 选 el-select 的选项（下拉也是 teleport 的，取最后可见的那个） */
export async function pickSelectOption(page: Page, optionText: string) {
  const item = page.locator('.el-select-dropdown:visible .el-select-dropdown__item')
    .filter({ hasText: optionText }).first()
  await item.click()
}

/** 等一条 ElMessage 并校验文案 */
export async function expectMessage(page: Page, text: string) {
  await expect(page.locator('.el-message').filter({ hasText: text }).first()).toBeVisible()
}
