import { defineConfig } from '@playwright/test'

/**
 * 课程管理系统 · UI 级端到端测试
 *
 * 前置：
 *   1) MySQL 3306 已启动、库已初始化（sql/init.bat）
 *   2) 后端 8082 已启动（backend\run.bat）
 *   3) 前端 5175 已启动（frontend\dev.bat）—— 没起也没关系，下面的 webServer 会自动拉起
 *
 * 跑法：npm test（在 e2e 目录）或双击根目录 run-e2e.bat
 *
 * 浏览器：用系统自带 Edge（channel: 'msedge'），不下载 Chromium，省掉外网依赖。
 *         若本机只装了 Chrome，把 channel 改成 'chrome' 即可。
 */
export default defineConfig({
  testDir: './specs',
  // 串行执行：用例之间共用一个测试学员，并行会互相干扰
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 60_000,
  expect: { timeout: 10_000 },
  reporter: [
    ['list'],
    ['html', { open: 'never', outputFolder: 'playwright-report' }]
  ],
  globalSetup: require.resolve('./global-setup'),

  use: {
    baseURL: process.env.E2E_BASE_URL || 'http://127.0.0.1:5175',
    channel: process.env.E2E_CHANNEL || 'msedge',
    headless: true,
    viewport: { width: 1500, height: 950 },
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai',
    actionTimeout: 15_000,
    navigationTimeout: 30_000,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure'
  },

  webServer: {
    command: 'cd ../frontend && npm run dev',
    url: 'http://127.0.0.1:5175',
    reuseExistingServer: true,
    timeout: 120_000
  },

  outputDir: 'test-results'
})
