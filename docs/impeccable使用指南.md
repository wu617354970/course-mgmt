# Impeccable 使用指南（课程管理系统）

> 目的：让你用一句话指令，就能让 AI 把页面做得更专业、更一致、更好用。  
> 官方文档：https://impeccable.style/docs/  
> 适用项目：本仓库 `course-mgmt`（Vue3 + Element Plus 后台型产品，模式为 **Operate：完成任务**）

---

## 1. 它是什么？

`impeccable` 是一套「设计向」Agent Skill。挂上 `/impeccable` 后，AI 会按设计流程工作，而不是随意改样式：

1. 先读产品上下文（`PRODUCT.md`）与视觉规范（`DESIGN.md`）
2. 再按你指定的命令（polish / critique / layout…）改页面
3. 能跑浏览器时，会看真实渲染结果，而不是只改代码猜效果

对本项目最有用的能力：

- 统一三角色（管理员 / 老师 / 学员）页面的视觉与交互
- 把「能用」的 Element Plus 列表页打磨成「好用、好看、好扫」
- 改文案、空态、错误态、响应式，而不是只改颜色

---

## 2. 怎么唤起？

在 Cursor 对话里直接输入（任选一种）：

```text
/impeccable
```

或带命令：

```text
/impeccable polish 登录页
/impeccable critique frontend/src/views/admin/Dashboard.vue
/impeccable layout 管理员学员列表
```

也可以自然语言（同样会走 skill）：

```text
用 impeccable 把老师点名页打磨一下，保持现有功能不变
```

> 只输入 `/impeccable` 时：AI 会给你「下一步建议菜单」，**不会自动改代码**，你选一条再确认。

---

## 3. 本项目推荐起步（第一次必做）

当前仓库还没有 `PRODUCT.md` / `DESIGN.md`。先建上下文，后面每次改页才会稳。

### 第一步：产品真相

```text
/impeccable init
```

会访谈并写入根目录 `PRODUCT.md`（用户是谁、核心任务、平台、约束等）。  
对本项目可提前告诉 AI：

- 产品：单校区培训机构课程管理
- 角色：管理员、老师、学员
- 核心链路：排课 → 点名 → 扣课时 → 请假 → 流水 → 统计
- 平台：Web
- 技术：Vue3 + Vite + Element Plus
- 设计目标：后台操作型 UI，扫读优先，克制表达

### 第二步：沉淀现有视觉

```text
/impeccable document
```

从现有代码提炼 `DESIGN.md`（色板、字体、间距、组件约定）。  
以后新页面会按这份规范走，避免「每页一种风格」。

### 第三步：先评再改（推荐）

```text
/impeccable critique frontend/src/views/Login.vue
```

先出问题清单和优先级，你确认后再：

```text
/impeccable polish frontend/src/views/Login.vue
```

---

## 4. 命令速查（按你想做什么选）

### 4.1 新建 / 规划

| 你说 | 做什么 |
|---|---|
| `/impeccable init` | 写 `PRODUCT.md` |
| `/impeccable shape 请假审批页` | 先出 UX/UI 方案，再写代码 |
| `/impeccable 做一页学员课时流水` | 新建或重做某个表面 |
| `/impeccable document` | 从现有 UI 生成 `DESIGN.md` |
| `/impeccable extract 表格操作栏` | 把重复样式抽成可复用体系 |

### 4.2 评价 / 体检

| 你说 | 做什么 |
|---|---|
| `/impeccable critique <页面>` | 设计评审：哪里拖后腿、先改什么 |
| `/impeccable audit <页面>` | 技术体检：无障碍、性能、响应式 |

### 4.3 打磨现有页（本项目最常用）

| 你说 | 适合场景 |
|---|---|
| `/impeccable polish <页面>` | 上线前总打磨：一致性、状态、细节 |
| `/impeccable layout <页面>` | 间距乱、层级弱、扫不过去 |
| `/impeccable typeset <页面>` | 字号层级糊成一团 |
| `/impeccable colorize <页面>` | 太灰、状态色不清晰 |
| `/impeccable quieter <页面>` | 太花、干扰多 |
| `/impeccable bolder <页面>` | 太弱、主操作不突出 |
| `/impeccable clarify <页面>` | 文案、错误提示、按钮语义不清 |
| `/impeccable adapt <页面>` | 手机/窄屏适配 |
| `/impeccable harden <页面>` | 空态、加载、失败、权限边界 |
| `/impeccable onboard <页面>` | 首次使用引导、空数据引导 |
| `/impeccable animate <页面>` | 有意义的动效（反馈/层级，不是炫技） |
| `/impeccable distill <页面>` | 信息过载，只留关键路径 |

### 4.4 浏览器里迭代（需前端已启动）

| 你说 | 做什么 |
|---|---|
| `/impeccable live` | 在页面上点选元素，多方案对比后保留一个 |
| `/impeccable generate 3 个更清晰的主按钮` | 不手动点选，直接出多个变体供选 |

---

## 5. 对本仓库的「抄作业」话术

把下面整段复制到 Cursor 即可（按需改路径）。

### A. 第一次建规范

```text
/impeccable init
然后 /impeccable document

这是课程管理系统（Operate 模式）：
- 三角色：管理员 / 老师 / 学员
- 核心任务：排课、点名课消、请假、流水、统计
- 技术栈：Vue3 + Element Plus
- 要求：保持功能与接口不变；遵循现有 .prettierrc；Vue 组件保持 html/js/css 分离；class 用 fd- + BEM
```

### B. 打磨单个页面

```text
/impeccable polish frontend/src/views/teacher/Attend.vue

目标：老师点名页更快完成「选课次 → 点名 → 提交」
约束：
1. 不改业务逻辑与 API
2. 保持 Element Plus 组件体系
3. 补齐空态 / 加载 / 错误态
4. 桌面优先，兼顾窄屏
5. 改完同步更新该组件 readme.md
```

### C. 先评审再动手（推荐省钱省时间）

```text
/impeccable critique frontend/src/views/admin/Dashboard.vue

请给出 P0/P1 问题清单，并问我下一步要 polish 还是 layout。
先别直接大改。
```

### D. 统一某一类页面

```text
/impeccable layout 管理员下列表页
范围：
- frontend/src/views/admin/Students.vue
- frontend/src/views/admin/Teachers.vue
- frontend/src/views/admin/Classes.vue
- frontend/src/views/admin/Lessons.vue

目标：筛选区、表格、操作列、分页节奏统一；扫读优先。
```

### E. 登录页体验优先

```text
/impeccable polish frontend/src/views/Login.vue
+ /impeccable clarify frontend/src/views/Login.vue

要求：角色切换清晰、错误提示可读、键盘可操作；不要做成营销落地页。
```

### F. 出货前总检

```text
前端已启动。请对以下页面依次：
1) /impeccable audit
2) /impeccable polish

页面：
- Login.vue
- layouts/MainLayout.vue
- admin/Dashboard.vue
- teacher/Attend.vue
- student/Dashboard.vue
```

---

## 6. 建议工作流（日常）

```text
想清楚页面目标
    ↓
/impeccable critique <页面>     ← 先看问题
    ↓
选一个命令（polish / layout / clarify…）
    ↓
AI 改代码 + 看浏览器效果
    ↓
你确认观感 / 提一句反馈
    ↓
需要时再 /impeccable quieter 或 bolder 微调
```

**原则：**

1. **一次只打磨一条用户路径**（例如「老师完成一次点名」），不要一次点全站
2. **Operate 页面克制表达**：一致性、扫读、状态完整 > 视觉炫技
3. **有规范先跟规范**：有 `DESIGN.md` 就 refinement；要换视觉世界再说 redesign
4. **先 critique 再 polish**：比直接「帮我美化」更稳

---

## 7. 页面优先级（本项目）

按「影响日常操作频率」建议顺序：

| 优先级 | 页面 | 原因 |
|---|---|---|
| P0 | `Login.vue` | 所有角色入口 |
| P0 | `layouts/MainLayout.vue` | 全局壳层，决定整体气质 |
| P0 | `teacher/Attend.vue` | 高频核心操作：点名课消 |
| P1 | `admin/Dashboard.vue` / `teacher/Dashboard.vue` / `student/Dashboard.vue` | 角色落地页 |
| P1 | `admin/Lessons.vue` / `teacher/Lessons.vue` | 排课与课次 |
| P1 | `*/Leaves.vue` | 请假审批链路 |
| P2 | `Students` / `Teachers` / `Classes` / `Stats` / `Ledgers` | 管理与查询页 |

---

## 8. 和 AI 协作时怎么说才有效？

好的指令通常包含四要素：

1. **命令**：`polish` / `layout` / `clarify`…
2. **目标页面**：文件路径或路由名
3. **成功标准**：例如「3 秒内找到待点名课次」
4. **硬约束**：不改 API、保留 Element Plus、遵循项目规范

弱指令示例：

```text
页面丑一点，帮我美化一下
```

强指令示例：

```text
/impeccable polish frontend/src/views/student/Dashboard.vue
成功标准：学员打开就能看到剩余课时、下次课、待审批请假；主信息 5 秒内扫完。
硬约束：不改接口；空态要有下一步引导；移动端不横向溢出。
```

---

## 9. 常见问题

### Q1：只说「美化」会怎样？

可以做，但 AI 容易改得散。优先用具体命令：`polish` / `layout` / `quieter`。

### Q2：会不会把后台做成营销站？

不会——本项目应按 **Operate** 模式：任务完成优先。若 AI 开始堆 hero、大留白、营销文案，直接说：

```text
这是 Operate 后台，请 quieter + distill，回到任务型界面
```

### Q3：没有 PRODUCT.md 也能改吗？

能，但一致性差。建议先 `init` + `document`，后面每次改页都更省事。

### Q4：改完还要我复制代码吗？

不需要。在 Agent 模式下应直接改仓库文件；你负责看效果和提反馈。

### Q5：和「用户实测」怎么配合？

- Impeccable：设计与体验打磨
- 用户实测（uat）：三角色功能走查，问题写入 `docs/uat/用户实测问题清单.md`

建议顺序：先 polish 关键页 → 再 uat 实测 → 按问题清单回炉。

---

## 10. 一句话记住

> **先 `/impeccable init` + `document` 立规范，再对具体页面 `critique` → `polish`；每次只说清「哪个页、做成什么样、什么不能动」。**

下次你可以直接甩一句：

```text
按 docs/impeccable使用指南.md，从 Login + MainLayout 开始 polish
```
