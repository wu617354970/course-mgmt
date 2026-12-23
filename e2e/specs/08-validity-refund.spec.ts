import { test, expect } from '@playwright/test'
import {
  expectMessage, formItem, loginAdmin, packagesOf, pickSelectOption, state
} from '../support/helpers'

/**
 * D32 有效期 / D33 待补课时 / D34 退费 —— UI 层验证。
 *
 * 为什么这条必须在浏览器里跑：
 *   「退费要输密码才真的退」是一个交互契约，接口测试只能证明服务端会拦，
 *   证明不了「管理员在界面上确实被要求再确认一次、且余额也是在确认之后才变」。
 */
test.describe('08 课时包售后：有效期 / 待补课时 / 退费两步走（D32 + D33 + D34）', () => {
  test('档案页显示到期日与待补课时；退费须「申请 + 密码审批」两步，密码错则不扣账', async ({ page }) => {
    const s = state()
    const before = await packagesOf(s.studentId)
    const engBefore = Number(before.get(s.engCtId)!.remainHours)
    expect(engBefore).toBeGreaterThan(0)   // 前置：英语包得有余额可退

    await loginAdmin(page)
    // 直接进详情页（比“列表→搜→点进去”少两跳，避开列表异步渲染的时序）
    await page.goto(`/#/admin/students/${s.studentId}`)

    // ---------- ① 三个区块都在 ----------
    const card = page.locator('.el-card').filter({ hasText: '课时包售后' })
    await expect(card).toBeVisible()
    await expect(card).toContainText('待补课时')
    await expect(card).toContainText('退费申请单')

    // 到期日列：充值默认 12 个月 → 显示「至 20xx-xx-xx」；也允许永久有效
    const firstPkgRow = card.locator('.el-table').first()
      .locator('.el-table__body tbody tr').first()
    await expect(firstPkgRow).toBeVisible()
    expect(await firstPkgRow.innerText()).toMatch(/(20\d\d-\d\d-\d\d)|永久有效/)

    // 没请过假 → 待补 0 课时
    await expect(card).toContainText('共 0 课时')

    // ---------- ② 申请退费（只落单，不动账） ----------
    // 页面根节点有 v-loading 遮罩：不等它消失，click 会落在遮罩上（静默无效）
    await expect(page.locator('.el-loading-mask')).toHaveCount(0)
    const applyBtn = card.getByRole('button', { name: '申请退费' })
    await expect(applyBtn).toBeEnabled()
    await applyBtn.click()
    const dlg = page.getByRole('dialog').filter({ hasText: '申请退费' })
    await expect(dlg).toBeVisible()

    // 选英语课程（数学包前序用例已消耗，英语包稳定有余额）
    await formItem(dlg, '课程').locator('.el-select').click()
    await pickSelectOption(page, s.engCtName)
    await expect(formItem(dlg, '退课时数')).toContainText('可退上限 ' + engBefore)

    // 预计退款 = 1 课时 × 加权均价 200
    await expect(formItem(dlg, '预计退款')).toContainText('¥' + s.engCtPrice.toFixed(2))

    await dlg.locator('textarea').first().fill('E2E 退费自测：家长申请退剩余课时')
    await dlg.getByRole('button', { name: '提交申请' }).click()
    await expectMessage(page, '退费申请已提交')

    // 列表出现「待审批」，且此刻余额没变
    const refundRows = card.locator('.el-table').last().locator('.el-table__body tbody tr')
    await expect(refundRows.filter({ hasText: '待审批' }).first()).toBeVisible()
    let api = await packagesOf(s.studentId)
    expect(Number(api.get(s.engCtId)!.remainHours)).toBe(engBefore)

    // ---------- ③ 密码错 → 拒绝且不记账 ----------
    await refundRows.filter({ hasText: '待审批' }).first()
      .getByRole('button', { name: '审批退款' }).click()
    const box = page.locator('.el-message-box:visible').last()
    await expect(box).toBeVisible()
    await box.locator('input').fill('definitely-wrong')
    await box.getByRole('button', { name: '确认退款' }).click()
    await expectMessage(page, '登录密码不正确')

    api = await packagesOf(s.studentId)
    expect(Number(api.get(s.engCtId)!.remainHours)).toBe(engBefore)

    // ---------- ④ 密码对 → 真正退款，余额 -1 ----------
    await refundRows.filter({ hasText: '待审批' }).first()
      .getByRole('button', { name: '审批退款' }).click()
    const box2 = page.locator('.el-message-box:visible').last()
    await expect(box2).toBeVisible()
    await box2.locator('input').fill('admin123')
    await box2.getByRole('button', { name: '确认退款' }).click()
    await expectMessage(page, '已退款')

    api = await packagesOf(s.studentId)
    expect(Number(api.get(s.engCtId)!.remainHours)).toBe(engBefore - 1)

    // 退费单状态变为「已退款」
    await expect(card.locator('.el-table').last()).toContainText('已退款')
  })
})
