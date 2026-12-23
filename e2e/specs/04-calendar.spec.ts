import { test, expect } from '@playwright/test'
import {
  gotoStudentList, loginAdmin, packagesOf, searchStudent, state
} from '../support/helpers'

test.describe('04 学员日历档案页（D27 + D31）', () => {
  test('分课程余额+折合金额、月度汇总、日历三态图例、流水含金额列', async ({ page }) => {
    const s = state()
    await loginAdmin(page)
    await gotoStudentList(page)
    await searchStudent(page, s.studentName)

    await page.locator('.el-table__body tbody tr').first()
      .getByRole('button', { name: '日历档案' }).click()
    await expect(page).toHaveURL(new RegExp(`#/admin/students/${s.studentId}`))

    // ---- ① 档案卡：两门课各自的课时 / 单价 / 折合金额 ----
    const profile = page.locator('.el-card.profile')
    await expect(profile).toContainText('课程余额（按课程分账）')
    const mathTag = profile.locator('.el-tag').filter({ hasText: s.mathCtName })
    const engTag = profile.locator('.el-tag').filter({ hasText: s.engCtName })
    await expect(mathTag).toBeVisible()
    await expect(engTag).toBeVisible()
    await expect(mathTag).toContainText('单价 ¥')
    await expect(mathTag).toContainText('折合 ¥')

    const pk = await packagesOf(s.studentId)
    await expect(mathTag).toContainText(`剩 ${pk.get(s.mathCtId)!.remainHours} 课时`)
    await expect(engTag).toContainText(`剩 ${pk.get(s.engCtId)!.remainHours} 课时`)

    // ---- ② 月度汇总条（D30：净消耗按课次日期归月）----
    const cal = page.locator('.el-card.calendar-card')
    for (const label of ['本月到课', '本月缺勤', '本月请假', '本月净消耗']) {
      await expect(cal.locator('.sitem').filter({ hasText: label })).toBeVisible()
    }

    // ---- ③ 日历本体：三态图例 + 月份选择器 ----
    await expect(cal.locator('.legend')).toContainText('到课')
    await expect(cal.locator('.legend')).toContainText('缺勤')
    await expect(cal.locator('.legend')).toContainText('请假')
    await expect(cal.locator('.el-date-editor')).toBeVisible()

    // ---- ④ 流水：必须有「金额(元)」列，且能看到充值的课程 ----
    const ledgerCard = page.locator('.el-card').filter({ hasText: '课时流水' }).first()
    await expect(ledgerCard).toContainText('金额(元)')
    await expect(ledgerCard).toContainText('充值')
    await expect(ledgerCard).toContainText(s.mathCtName)

    // ---- ⑤ 个人统计卡存在（分课程课时包）----
    await expect(page.locator('.el-card').filter({ hasText: '个人统计' }).first()).toBeVisible()
  })
})
