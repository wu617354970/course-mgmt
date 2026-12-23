# 课程管理系统 · UI 端到端测试（Playwright）

用真实浏览器（系统自带 Edge）点真实页面，验证「一个课时包一行 / 分课程余额 / 单价与金额 / 点名扣课时 / 手工课消 / 角色隔离」这些**只有界面层才看得见**的行为。

| 层 | 工具 | 覆盖什么 |
|---|---|---|
| 接口级 | `scripts/verify.py` | 接口契约、边界、错误码 |
| **界面级** | **本目录** | 页面渲染、合并单元格、弹窗交互、路由守卫 |

---

## 1. 前置条件

1. MySQL 3306 已启动，库已初始化（`sql/init.bat`）
2. 后端 8082 已启动（`backend\run.bat`）
3. 前端 5175：没起也没关系，`webServer` 会自动拉起（`reuseExistingServer: true`）

## 2. 怎么跑

```bat
:: 推荐：根目录双击
run-e2e.bat

:: 或者手动
cd e2e
npm install            :: 首次
npx playwright test    :: 跑全部
npx playwright test --headed          :: 看着它点
npx playwright test specs/02-student-packages.spec.ts
npx playwright show-report            :: 看 HTML 报告
```

首次跑如果提示找不到浏览器：本配置用的是 `channel: 'msedge'`（系统 Edge，**不下载 Chromium**）。
只想用 Chrome 时设环境变量 `E2E_CHANNEL=chrome`。

## 3. 用例清单（12 个）

| 文件 | 用例 | 断言要点 |
|---|---|---|
| `01-auth` | 5 个 | 未登录被弹回登录页；错误密码停留并提示；管理员菜单 9 项；老师菜单 4 项且敲管理地址被重定向；退出后 token 清空 |
| `02-student-packages` | 2 个 | **一个课时包一行**：第一行 5 个单元格 `rowspan=2`、第二行只剩 5 格；表头**没有**「剩余合计 / 累计充值」；两门课单价不同；无包学员仍占一行显示「未充课时」 |
| `03-topup` | 1 个 | 选课程自动带出挂牌单价；切课程单价跟着变；填 2 课时实时算出 `¥400.00`；提交后**只有该课程**余额/金额变化（与后端 `course-hours` 交叉核对）；流水抽屉里出现 TOP_UP + 课程 + 金额 |
| `04-calendar` | 1 个 | 档案卡两门课各自「剩 N 课时 · 单价 ¥X · 折合 ¥Y」；月度汇总「本月到课/缺勤/请假/净消耗」；日历三态图例；流水表有「金额(元)」列 |
| `05-teacher-attendance` | 1 个 | 从「我的课表」进点名页；应到名单只有该学员且显示**本课所属课程**余额；提交后数学 −1、英语不变；**重复提交幂等**不再扣 |
| `06-manual-consume` | 1 个 | 手工课消弹窗自动选中在班班级并显示「扣哪个课程包」；登记后数学 −1、英语不变；日历里能查到这次补课（证明是真课次而非只写流水） |
| `07-student-role` | 1 个 | 学员菜单 6 项无管理入口；敲管理地址被弹回；首页「我的课时包」两门课各带单价与折合；「我的档案与日历」「我的统计」分课程展示 |

**设计原则**：每个断言都拿 UI 显示值去和后端接口值**交叉核对**（`packagesOf()`），所以用例互不依赖执行顺序，单独跑某一个也能过。

## 4. 数据隔离

`global-setup.ts` 用真实 API 造一批**独立数据**，全程不碰种子数据：

```
E2E学员_<时间戳>   两个课时包（数学 2 课时 @100 + 英语 3 课时 @200）
E2E无包_<时间戳>   没有课时包的对照学员
E2E数学班_<时间戳> 专属班级（只放这一个学员）→ 点名不会污染其他学员
（明天一节专属课次，自动避开老师已有课次的时段）
```

所以**可以反复跑**，每次都是新数据。清理：

```bat
set MYSQL_PWD=course123
H:\mysql8.4\bin\mysql.exe --host=127.0.0.1 --port=3306 --user=course --default-character-set=utf8mb4 course_mgmt < sql\cleanup-e2e.sql
```

## 5. 目录

```
e2e/
  playwright.config.ts    配置（Edge、串行、trace/截图保留失败现场）
  global-setup.ts         造数据（纯 HTTP，**自己建 E2E数学/E2E英语 课程**，不依赖种子）
  support/helpers.ts      登录、读表格 DOM、按 label 定位表单项、后端交叉核对
  specs/                  8 个 spec / 13 个用例
  .e2e-state.json         本次运行的数据（自动生成，可删）
  playwright-report/      HTML 报告（自动生成）
```

## 6. 踩过的坑（给后续维护）

| 现象 | 原因 | 解决 |
|---|---|---|
| `strict mode violation: ... resolved to 3 elements` | `.el-form-item` 用 `hasText` 模糊匹配，「班级」同时命中「扣哪个课程包（…班级所属课程…）」「扣课时（留空=班级默认）」 | `helpers.formItem()` 按 `label` **精确文本**定位 |
| `element(s) not found` | `filter({ has })` 里传了 `scope.locator(...)`（绝对锚点），语义变成「表单项内部包含 dialog 下的 label」 | `has` 必须传**相对**定位器（从 `scope.page()` 起） |
| `TEACHER_TIME_CONFLICT` | 上一轮遗留的同一老师课次占用了写死的时段 | `global-setup` 从 08:00 逐小时试，自动找空闲时段 |
| 弹窗里读到旧值/空值 | Element Plus 的 dialog、select 下拉都 teleport 到 `body` 且关闭后仍留在 DOM | 一律用 `:visible` 过滤 |
| 点了「申请退费」什么都没发生，也没报错 | ① `askApprove` 用了 `ElMessageBox.prompt` 但只 import 了 `ElMessage` → 点击后 ReferenceError 被 catch 吞掉，弹框永远不出来（**真 bug，已修**）；② 页面根节点 `v-loading` 遮罩吃掉点击（全量跑接口更慢时才会命中） | ① import 补齐 + catch 里带上 `e.message`；② 点击前 `await expect(page.locator('.el-loading-mask')).toHaveCount(0)` |
| 同一用例单跑过、全量串行跑失败 | ① 前序用例把数据改得更“满”（余额、课次），接口变慢 → 时序竞态；② **真 bug**：前序用例把数学包扣到 0 后，退费弹窗默认选中它，`el-input-number` 出现 `min=0.5 > max=0` → 渲染报错、弹窗打不开 | ① 入口改成直达详情页 URL、弹窗用 `getByRole('dialog')`；② **务必修复算法**：默认选「有余额」的课程包，且 `:max="Math.max(maxRefundHours, 0.5)"` |

## 7. `08-validity-refund`（D32–D34）

这条用例专门守“**退费要输密码才真的退**”这个交互契约：

1. 档案页三个区块都在（课时包售后 / 待补课时 / 退费申请单），到期日列有值；
2. 点「申请退费」→ 选课程、看“可退上限”与“预计退款”实时算对；
3. 提交后列表出现「待审批」，**后端交叉核对余额没变**（申请不动账）；
4. 点「审批退款」输**错密码** → 提示“登录密码不正确”，**余额依然没变**；
5. 再输**正确密码** → “已退款”，余额减 1，退费单变「已退款」。

> 接口测只能证明服务端会拦；能证明“管理员在界面上确实被要求再确认一次、
> 且余额是在确认之后才变”的，只有这条。
