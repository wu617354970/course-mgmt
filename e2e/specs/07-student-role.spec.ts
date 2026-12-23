import { test, expect } from '@playwright/test'
import { loginStudent, packagesOf, state } from '../support/helpers'

test.describe('07 学员端：只看自己，课时按课程分开展示（D31）', () => {
  test('首页课时包、越权被拦、档案与日历、我的统计', async ({ page }) => {
    const s = state()
    await loginStudent(page)
    await expect(page).toHaveURL(/\/student\/dashboard/)

    // ---- 菜单只有学员的 6 项，没有管理员入口 ----
    await expect(page.locator('.el-menu-item')).toHaveCount(6)
    await expect(page.locator('.el-menu-item').filter({ hasText: '学员管理' })).toHaveCount(0)

    // ---- 直接敲管理员地址 → 被护栏弹回自己的首页 ----
    await page.goto('/#/admin/students')
    await expect(page).toHaveURL(/\/student\/dashboard/)

    // ---- 首页：我的课时包（两门课各自课时 / 单价 / 折合金额）----
    await expect(page).toHaveURL(/\/student\/dashboard/)
    const pkgCard = page.locator('.el-card').filter({ hasText: '我的课时包' }).first()
    const mathTag = pkgCard.locator('.el-tag').filter({ hasText: s.mathCtName })
    const engTag = pkgCard.locator('.el-tag').filter({ hasText: s.engCtName })
    await expect(mathTag).toBeVisible()
    await expect(engTag).toBeVisible()
    await expect(mathTag).toContainText('单价 ¥')
    await expect(mathTag).toContainText('折合 ¥')

    const pk = await packagesOf(s.studentId)
    await expect(mathTag).toContainText(`剩 ${pk.get(s.mathCtId)!.remainHours} 课时`)
    await expect(engTag).toContainText(`剩 ${pk.get(s.engCtId)!.remainHours} 课时`)

    // ---- 我的档案与日历（复用同一组件）----
    await page.locator('.el-menu-item').filter({ hasText: '我的档案与日历' }).click()
    await expect(page).toHaveURL(/\/student\/profile/)
    await expect(page.locator('.el-card.profile')).toContainText('课程余额（按课程分账）')

    // ---- 我的统计：分课程课时包表格（含单价与剩余折合）----
    await page.locator('.el-menu-item').filter({ hasText: '我的统计' }).click()
    await expect(page).toHaveURL(/\/student\/stats/)
    const statTable = page.locator('.el-table').first()
    await expect(statTable).toContainText(s.mathCtName)
    await expect(statTable).toContainText(s.engCtName)
    await expect(page.locator('.el-table th').filter({ hasText: '单价(元/课时)' })).toBeVisible()
  })
})
