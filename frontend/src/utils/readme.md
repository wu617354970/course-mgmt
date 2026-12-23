# utils

前端通用工具。

## teacher.ts

老师姓名与所属公司的展示文案。

| 函数 | 说明 |
|---|---|
| `teacherLabel(name, company)` | 有公司时显示 `姓名（公司）` |
| `clazzCompanyLabel(clazzName, company, extra)` | 班级下拉带出公司 |

## labels.ts

业务枚举中文展示与 Element Plus `el-tag` 的 `type` 映射。

### API

| 函数 / 常量 | 说明 |
|---|---|
| `lessonStatusLabel` / `lessonStatusTagType` | 课次状态文案与 Tag 色 |
| `leaveStatusLabel` / `leaveStatusTagType` | 请假状态 |
| `ledgerTypeLabel` / `ledgerTypeTagType` | 课时流水类型 |
| `entityStatusLabel` | ACTIVE/DISABLED |
| `attendStatusLabel` | 到课/缺勤/请假 |
| `LESSON_STATUS_OPTIONS` 等 | 筛选项 `{ label, value }` |

### 约定

- Tag 的 `type` **禁止**传空字符串（会触发 ElTag 校验警告），`SCHEDULED` 等未完成态用 `primary`。
