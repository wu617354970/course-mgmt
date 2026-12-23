import { test, expect } from '@playwright/test'
import {
  dialog, expectMessage, formItem, gotoStudentList, loginAdmin, packagesOf,
  pickSelectOption, searchStudent, state
} from '../support/helpers'

test.describe('03 充课时：按课程充值、单价带出、金额实时计算（D31）', () => {
  test('给英语课时包充值：数学包余额不受影响，并产生带金额的流水', async ({ page }) => {
    const s = state()
    await loginAdmin(page)
    await gotoStudentList(page)
    await searchStudent(page, s.studentName)

    const before = await packagesOf(s.studentId)
    const engBefore = before.get(s.engCtId)!
    const mathBefore = before.get(s.mathCtId)!

    await page.locator('.el-table__body tbody tr').first()
      .getByRole('button', { name: '充课时' }).click()

    const dlg = dialog(page)
    await expect(dlg.locator('.el-dialog__title')).toContainText('充课时')

    const priceItem = formItem(dlg, '单价(元/课时)')
    const hoursItem = formItem(dlg, '课时数')
    const courseItem = formItem(dlg, '课程')

    // 默认课程取第一行的课程 → 单价自动带出该课程挂牌价
    await expect(priceItem.locator('input')).toHaveValue(new RegExp(`^${s.mathCtPrice}(\\.0+)?$`))

    // 切到英语 → 单价自动变成英语的挂牌价
    await courseItem.locator('.el-select').first().click()
    await pickSelectOption(page, s.engCtName)
    await expect(priceItem.locator('input')).toHaveValue(new RegExp(`^${s.engCtPrice}(\\.0+)?$`))

    // 填 2 课时 → 本次金额实时 = 2 × 200
    const hoursInput = hoursItem.locator('input')
    await hoursInput.fill('2')
    await hoursInput.blur()
    await expect(dlg.locator('.amount')).toHaveText('¥400.00')

    await dlg.getByRole('button', { name: '提交' }).click()
    await expectMessage(page, '已提交')

    // ---- 后端交叉核对：只英语 +2 课时、+400 元；数学纹丝不动 ----
    const after = await packagesOf(s.studentId)
    const engAfter = after.get(s.engCtId)!
    const mathAfter = after.get(s.mathCtId)!
    expect(Number(engAfter.remainHours)).toBe(Number(engBefore.remainHours) + 2)
    expect(Number(engAfter.totalAmount)).toBe(Number(engBefore.totalAmount) + 400)
    expect(Number(mathAfter.remainHours)).toBe(Number(mathBefore.remainHours))
    expect(Number(mathAfter.totalAmount)).toBe(Number(mathBefore.totalAmount))

    // ---- UI 同步：该行剩余与折合金额都变了 ----
    const rowText = await page.locator('.el-table__body tbody tr')
      .filter({ hasText: s.engCtName }).first().innerText()
    expect(rowText).toContain(String(engAfter.remainHours))
    expect(rowText).toContain(Number(engAfter.remainAmount).toFixed(2))

    // ---- 流水里能看到这笔钱（类型「充值」+ 课程 + 金额）----
    await page.locator('.el-table__body tbody tr').first()
      .getByRole('button', { name: '流水' }).click()
    const drawer = page.locator('.el-drawer:visible')
    await expect(drawer.locator('.el-table__header-wrapper')).toContainText('金额(元)')
    const firstLedger = drawer.locator('.el-table__body tbody tr').first()
    await expect(firstLedger).toContainText('充值')
    await expect(firstLedger).toContainText(s.engCtName)
    await expect(firstLedger).toContainText('400')
  })
})
