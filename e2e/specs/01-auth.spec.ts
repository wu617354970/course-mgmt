import { test, expect } from '@playwright/test'
import { loginAdmin, loginTeacher } from '../support/helpers'

test.describe('01 登录与角色隔离', () => {
  test('未登录访问受保护页面 → 弹回登录页', async ({ page }) => {
    await page.goto('/#/admin/students')
    await expect(page).toHaveURL(/#\/login/)
    await expect(page.getByRole('button', { name: '登录' })).toBeVisible()
  })

  test('密码错误 → 停在登录页并提示', async ({ page }) => {
    await page.goto('/#/login')
    await page.getByPlaceholder('admin / chelizi / wty').fill('admin')
    await page.locator('input[type="password"]').fill('definitely-wrong')
    await page.getByRole('button', { name: '登录' }).click()
    await expect(page.locator('.el-message').first()).toBeVisible()
    await expect(page).toHaveURL(/#\/login/)
  })

  test('管理员登录 → 首页看板 + 菜单 9 项（含学员管理）', async ({ page }) => {
    await loginAdmin(page)
    await expect(page).toHaveURL(/\/admin\/dashboard/)
    await expect(page.locator('.el-menu-item')).toHaveCount(9)
    await expect(page.locator('.el-menu-item').filter({ hasText: '学员管理' })).toHaveCount(1)
    await expect(page.locator('.el-header')).toContainText('管理员')
  })

  test('老师登录 → 菜单 4 项；直接敲管理员地址会被重定向', async ({ page }) => {
    await loginTeacher(page)
    await expect(page).toHaveURL(/\/teacher\/dashboard/)
    await expect(page.locator('.el-menu-item')).toHaveCount(4)
    await expect(page.locator('.el-menu-item').filter({ hasText: '学员管理' })).toHaveCount(0)

    await page.goto('/#/admin/students')
    await expect(page).toHaveURL(/\/teacher\/dashboard/)
  })

  test('退出后 token 清空，再访问受保护页面回到登录页', async ({ page }) => {
    await loginAdmin(page)
    await page.getByRole('button', { name: '退出' }).click()
    await expect(page).toHaveURL(/#\/login/)

    await page.goto('/#/admin/dashboard')
    await expect(page).toHaveURL(/#\/login/)
  })
})
