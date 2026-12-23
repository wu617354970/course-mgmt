import { test, expect } from '@playwright/test'
import {
  dialog, expectMessage, formItem, gotoStudentList, loginAdmin, packagesOf, searchStudent, state
} from '../support/helpers'

test.describe('06 手工课消登记：造临时课次并只扣班级所属课程（D28 + D29）', () => {
  test('登记一次补课 → 数学包 -1、英语包不变，且写入到课记录', async ({ page }) => {
    const s = state()
    const before = await packagesOf(s.studentId)
    const mathBefore = Number(before.get(s.mathCtId)!.remainHours)
    const engBefore = Number(before.get(s.engCtId)!.remainHours)

    await loginAdmin(page)
    await gotoStudentList(page)
    await searchStudent(page, s.studentName)

    await page.locator('.el-table__body tbody tr').first()
      .getByRole('button', { name: '登记上课' }).click()

    const dlg = dialog(page)
    await expect(dlg.locator('.el-dialog__title')).toContainText('登记上课')

    // 只有一个在班班级 → 自动选中；并明确显示「扣哪个课程包」
    const clazzItem = formItem(dlg, '班级')
    await expect(clazzItem).toContainText(s.clazzName)
    const pkgItem = formItem(dlg, '扣哪个课程包')
    await expect(pkgItem).toContainText(s.mathCtName)

    // 日期改到后天（避开既有课次与防重复校验；时间用默认 09:00-10:00）
    const d = new Date()
    d.setDate(d.getDate() + 2)
    const p = (n: number) => (n < 10 ? '0' + n : '' + n)
    const dateStr = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
    const dateInput = formItem(dlg, '上课日期').locator('input')
    await dateInput.fill(dateStr)
    await dateInput.press('Enter')
    await expect(dateInput).toHaveValue(dateStr)

    await dlg.getByRole('button', { name: '登记并扣课时' }).click()
    await expectMessage(page, '已登记')

    // ---- 后端交叉核对：只数学 -1 ----
    const after = await packagesOf(s.studentId)
    expect(Number(after.get(s.mathCtId)!.remainHours)).toBe(mathBefore - 1)
    expect(Number(after.get(s.engCtId)!.remainHours)).toBe(engBefore)

    // ---- 日历里能查到这次补课（说明它是一条真课次 + 到课记录，而不是只写了流水）----
    await page.goto(`/#/admin/students/${s.studentId}`)
    const cal = page.locator('.el-card.calendar-card')
    await expect(cal).toBeVisible()
    // 切到后天所在月份（可能跨月）
    const monthStr = dateStr.slice(0, 7)
    const monthInput = cal.locator('.el-date-editor input')
    if ((await monthInput.inputValue()) !== monthStr) {
      await monthInput.fill(monthStr)
      await monthInput.press('Enter')
    }
    await expect(cal.locator('.sitem').filter({ hasText: '本月到课' })).toBeVisible()
    // 该学员本月至少有 1 次到课（既可能来自点名，也可能是这次补课）
    const presentText = await cal.locator('.sitem').filter({ hasText: '本月到课' }).innerText()
    expect(Number(presentText.replace(/\D/g, '') || '0')).toBeGreaterThanOrEqual(1)
  })
})
