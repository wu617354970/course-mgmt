import { test, expect } from '@playwright/test'
import {
  expectMessage, loginTeacher, packagesOf, state
} from '../support/helpers'

test.describe('05 老师点名：只扣该课次所属课程（D29）', () => {
  test('点名到课后数学包 -1，英语包不变；余额不足不影响提交', async ({ page }) => {
    const s = state()
    const before = await packagesOf(s.studentId)
    const mathBefore = Number(before.get(s.mathCtId)!.remainHours)
    const engBefore = Number(before.get(s.engCtId)!.remainHours)

    await loginTeacher(page)
    await page.goto('/#/teacher/lessons')
    await expect(page.locator('.el-table__body tbody tr').first()).toBeVisible()

    // 找到「我的课表」里那节专属课次（同时按日期与班级过滤，避免撞上种子数据）
    const row = page.locator('.el-table__body tbody tr')
      .filter({ hasText: s.lessonDate })
      .filter({ hasText: s.clazzName })
      .first()
    await row.scrollIntoViewIfNeeded()
    await expect(row).toBeVisible()
    await row.getByRole('button', { name: '点名' }).click()

    // 进入点名页：应到名单只有这名测试学员，且显示的是「本课所属课程」的余额
    await expect(page).toHaveURL(new RegExp(`#/teacher/lessons/${s.lessonId}/attend`))
    const roster = page.locator('.el-table__body tbody tr')
    await expect(roster).toHaveCount(1)
    await expect(roster.first()).toContainText(s.studentName)
    await expect(roster.first()).toContainText(String(mathBefore))

    // 默认即「到课」，直接提交
    await expect(roster.first().locator('.el-radio.is-checked')).toContainText('到课')
    await page.getByRole('button', { name: '提交点名' }).click()
    await expectMessage(page, '点名成功')

    // ---- 后端交叉核对：只数学 -1 ----
    const after = await packagesOf(s.studentId)
    expect(Number(after.get(s.mathCtId)!.remainHours)).toBe(mathBefore - 1)
    expect(Number(after.get(s.engCtId)!.remainHours)).toBe(engBefore)

    // ---- 重复提交幂等：再点一次不会重复扣 ----
    await page.goto(`/#/teacher/lessons/${s.lessonId}/attend`)
    await expect(page.locator('.el-table__body tbody tr').first()).toBeVisible()
    await page.getByRole('button', { name: '提交点名' }).click()
    await expectMessage(page, '点名成功')
    const after2 = await packagesOf(s.studentId)
    expect(Number(after2.get(s.mathCtId)!.remainHours)).toBe(mathBefore - 1)
  })
})
