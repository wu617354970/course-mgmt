import { test, expect } from '@playwright/test'
import {
  gotoStudentList, loginAdmin, packagesOf, readTable, searchStudent, state
} from '../support/helpers'

/** 在「一个课时包一行」的表格里，按课程名找到那一行，并返回该行的几个关键单元格 */
function rowOfCourse(rows: { text: string }[][], courseName: string) {
  for (const r of rows) {
    const idx = r.findIndex((c) => c.text === courseName)
    if (idx >= 0) {
      return {
        price: r[idx + 1]?.text,
        total: r[idx + 2]?.text,
        remain: r[idx + 3]?.text,
        amount: r[idx + 4]?.text
      }
    }
  }
  return null
}

test.describe('02 学员列表：一个课时包一行（D29 + D31）', () => {
  test('同学员的多门课各占一行，学员信息纵向合并，且没有跨课程合计列', async ({ page }) => {
    const s = state()
    await loginAdmin(page)
    await gotoStudentList(page)
    await searchStudent(page, s.studentName)

    const t = await readTable(page)

    // ---- 表头：该有的有，该去掉的必须没有 ----
    expect(t.headers.some((h) => h.includes('课程'))).toBeTruthy()
    expect(t.headers.some((h) => h.includes('单价'))).toBeTruthy()
    expect(t.headers.some((h) => h.includes('累计充值课时'))).toBeTruthy()
    expect(t.headers.some((h) => h.includes('剩余课时'))).toBeTruthy()
    expect(t.headers.some((h) => h.includes('剩余折合金额'))).toBeTruthy()
    // 旧的「学员级合计」两列必须消失
    expect(t.headers).not.toContain('剩余合计')
    expect(t.headers).not.toContain('累计充值')

    // ---- 结构：两行；第一行的 学员ID/姓名/电话/状态/操作 各带 rowspan=2 ----
    expect(t.rows.length).toBe(2)
    const r1 = t.rows[0]
    const r2 = t.rows[1]
    const spanned = r1.filter((c) => c.rowspan === '2')
    expect(spanned.length).toBe(5)
    expect(r1[1].text).toContain(s.studentName)
    // 第二行被吃掉了 5 个合并格，只剩 课程/单价/累计/剩余/折合
    expect(r2.length).toBe(5)

    // ---- 内容：两门课各自的价格与余额，并与后端交叉核对 ----
    const pk = await packagesOf(s.studentId)
    const math = pk.get(s.mathCtId)!
    const eng = pk.get(s.engCtId)!
    expect(math).toBeTruthy()
    expect(eng).toBeTruthy()

    const mathRow = rowOfCourse(t.rows, s.mathCtName)
    const engRow = rowOfCourse(t.rows, s.engCtName)
    expect(mathRow).not.toBeNull()
    expect(engRow).not.toBeNull()

    expect(Number(mathRow!.remain)).toBe(Number(math.remainHours))
    expect(Number(mathRow!.total)).toBe(Number(math.totalHours))
    expect(mathRow!.amount).toContain(Number(math.remainAmount).toFixed(2))
    expect(Number(engRow!.remain)).toBe(Number(eng.remainHours))
    expect(engRow!.amount).toContain(Number(eng.remainAmount).toFixed(2))
    // 两门课单价不同（数学 100 / 英语 200）
    expect(mathRow!.price).not.toBe(engRow!.price)
  })

  test('没有课时包的学员不会凭空消失，占一行显示「未充课时」', async ({ page }) => {
    const s = state()
    await loginAdmin(page)
    await gotoStudentList(page)
    await searchStudent(page, s.emptyStudentName)

    const t = await readTable(page)
    expect(t.rows.length).toBe(1)
    const texts = t.rows[0].map((c) => c.text).join(' | ')
    expect(texts).toContain('未充课时')
    // 只有一行时不产生合并
    expect(t.rows[0][0].rowspan ?? '1').toBe('1')
  })
})
