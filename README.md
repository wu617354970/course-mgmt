# 课程管理系统（MVP）

单校区培训机构课程管理：排课 → 点名 → 自动扣课时 → 请假审批 → 课时流水 → 统计。

本项目采用 [MIT License](LICENSE)。
规格以 `课程管理系统-规格修订版-拷问定稿.md` 为准（与原始提示词冲突时以修订版为准）。

> 想先看全局：打开 **`docs/architecture/system-architecture-mindmap.html`**，再读 **`docs/architecture/课程管理系统-架构设计.md`**。
>
> 想知道整套系统怎么实现、该记住哪些模块名和知识点：读 **`docs/课程管理系统-全栈实现导读.md`**。
>
> 想弄懂代码怎么跑起来的：先看 **`docs/课程管理系统-架构入门讲解.md`**（前端视角讲后端，含请求全链路、分层、事务/乐观锁、动手加字段教学）。
>
> 想知道「现在有哪些坑、先修哪个」：看 **`docs/代码现状体检报告-问题清单与修复方案.md`**（按 P0/P1/P2 分级，每条含根因定位与修复代码）。

---

## 1. 目录

```text
course-mgmt/
  backend/            Spring Boot 2.7.18（Java 8）+ MyBatis XML
    src/main/java/com/thunisoft/course/
      common/         统一错误体、分页、全局异常
      config/         CORS、拦截器注册、PasswordEncoder
      security/       手写 JWT(HS256)、鉴权拦截器、@RequireRole
      entity/         15 张表实体
      dto/            请求/视图 DTO
      mapper/         Mapper 接口（SQL 在 resources/mapper/*.xml）
      service/        业务规则（课消/冲正/请假/统计）
      controller/     REST
    run.bat           离线 classpath 启动脚本
  frontend/           Vue3 + Vite + TS + Element Plus + Pinia + Axios
    src/api/          REST 封装
    src/router/       hash 路由 + 角色守卫
    src/layouts/      侧栏布局
    src/views/        admin(9) / teacher(5) / student(5)
  sql/
    schema.sql        15 张表
    data.sql          当前项目初始化数据
    init.bat          一键重建表并导入初始化数据
    README.md         脚本说明与初始化账号
    cleanup-e2e.sql   清理界面测试数据
    cleanup-test-data.sql  清理接口自测数据
  scripts/
    verify.py         接口自测
    seed-check.py     初始化数据核验
```

---

## 2. 环境要求

| 组件 | 版本 | 本机状态 |
|---|---|---|
| JDK | 8（1.8.0_291） | ✅ `D:\software\JDK8`（JAVA_HOME 已指向） |
| Maven | 3.9.14 | ✅ `D:\maven\apache-maven-3.9.14` |
| MySQL | 8.4.8 | ✅ 免安装版 `H:\mysql8.4`，**未注册服务，需手动启动** |
| Node.js | ≥ 18 | ✅ 可用系统 Node，或便携版 `course-mgmt/.tools/node` |

### 与原始文档的技术栈偏差（已确认）

| 项 | 原始文档 | 实际 | 原因 |
|---|---|---|---|
| Spring Boot | 3.x | **2.7.18** | 要求开发用 JDK8，Boot 3 强制 Java 17 |
| javax/jakarta | jakarta.* | **javax.*** | 随 Boot 2.7 |
| MySQL 驱动 | — | mysql-connector-java **8.0.29** | 离线仓库 8.0.33 只有重定向 POM；已排除 protobuf |
| 安全框架 | JWT + BCrypt | **手写 JWT + 仅 spring-security-crypto** | 不入 Spring Security 全家桶，避免与 MVC 拦截器打架 |
| 业务代码/表结构 | — | **完全一致** | 无改动 |

---

## 3. 数据库

### 3.1 启动 MySQL（未注册 Windows 服务）

```bat
H:\mysql8.4\bin\mysqld.exe --basedir=H:\mysql8.4 --datadir=H:\mysql8.4\data --port=3306
```

> 注意：`my-local.ini` 里的 `basedir=K:/mysql8.4`、`datadir=E:/workspace/lcjdjd-mysql-data` 是旧路径，启动时请按上面显式传参，不要用该 ini。

### 3.2 初始化

已建库 `course_mgmt`（utf8mb4）与专用账号（**不用 root**）：

```sql
-- 一次性执行（已执行过）
CREATE DATABASE course_mgmt DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'course'@'localhost' IDENTIFIED BY 'course123';
CREATE USER 'course'@'127.0.0.1' IDENTIFIED BY 'course123';
GRANT ALL PRIVILEGES ON course_mgmt.* TO 'course'@'localhost';
GRANT ALL PRIVILEGES ON course_mgmt.* TO 'course'@'127.0.0.1';
```

重建表与数据：

```bat
cd /d course-mgmt\sql
init.bat
```

> `application.yml` 默认账号是 `course / course123`，可用 `DB_USER` / `DB_PASSWORD` 覆盖。`init.bat` 会按这个密码执行 `schema.sql` 和 `data.sql`。

---

## 4. 后端启动

```bat
cd /d course-mgmt\backend
mvn -o -B -DskipTests compile
mvn -o -B dependency:build-classpath -Dmdep.outputFile=target\cp.txt
run.bat
```

- 端口 `8082`，context-path `/`，API 前缀 `/api/v1`
- `-o` 为离线模式（用本地 `D:\mavenRep`，不联网）；首次换机需去掉 `-o`，走 `maven.r.io` 镜像
- **不用 `spring-boot:run`**：离线仓库缺 `spring-boot-maven-plugin:2.7.18`，`run.bat` 直接用 `java -cp` 启动

---

## 5. 前端启动

```bat
cd /d course-mgmt\frontend
yarn
yarn dev
```

或直接双击 `frontend\dev.bat`（内部已指向便携版 Node，日志写入 `frontend\dev.log`）。

- 端口 `5175`，Vite 已配 `/api` → `http://127.0.0.1:8082`
- 路由为 hash 模式（`#/login`）

---

## 6. 演示账号

| 用户名 | 密码 | 角色 | 绑定 |
|---|---|---|---|
| admin | admin123 | ADMIN | — |
| chelizi | 123456 | TEACHER | 车厘子 |
| liang | 123456 | TEACHER | 梁教练 |
| jenny | 123456 | TEACHER | Jenny |
| wty | 123456 | STUDENT | 吴天宇 |

### 初始化数据

| 课程 | 默认扣课时 | 挂牌单价 | 班级 | 老师 | 所属公司 | 上课时间 |
|---|---|---|---|---|---|---|
| 乐高 | 1.5 | 180 | 车库创客 | 车厘子 | 车库创客 | 每周六 09:00-10:30 |
| 篮球 | 1.0 | 150 | 承乐篮球 | 梁教练 | 承乐篮球 | 每周日 17:20-18:50 |
| 英语 | 2.0 | 200 | 阿帕图 | Jenny | 阿帕图 | 每周六 13:30-15:30 |

| 学员 | 在班 | 课时包 |
|---|---|---|
| 吴天宇 | 车库创客 + 承乐篮球 + 阿帕图 | **未充课时**（列表仍占一行） |

课次按初始化当天起 90 天生成：周六乐高、周六英语、周日篮球；法定节假日跳过。当前节假日 4 条：元旦 2027-01-01~03、春节 2027-02-06。

| 表 | 初始化后 |
|---|---|
| user | 5 |
| teacher | 3 |
| student | 1 |
| course_type | 3 |
| clazz | 3 |
| clazz_student | 3 |
| student_course_hours | 0 |
| holiday | 4 |
| lesson | 随当天日期变化，约 30~40 节 |

---

## 7. 接口契约

- 成功：HTTP 2xx 直接返回业务 JSON，**无 `{code,message,data}` 信封**
- 失败：4xx/5xx + `{ "code": "...", "message": "中文说明", "details": [...] }`
- 分页：请求 `offset`(从 0) + `limit`；响应 `{offset, limit, total, data}`；空列表为 `[]`
- 无体操作返回 `204`
- 字段 JSON `camelCase`，库列 `snake_case`

### 时间格式（前后端约定）

| 类型 | 格式 | 示例 |
|---|---|---|
| 日期 | `yyyy-MM-dd` | `2026-11-14` |
| 时间 | `HH:mm:ss` | `09:00:00` |
| 时间戳 | ISO-8601 带偏移 | `2026-11-09T10:30:00+08:00` |

### 点名响应（含警告）

```json
{
  "lessonId": 3,
  "lessonStatus": "DONE",
  "results": [{ "studentId": 4, "status": "PRESENT", "deductHours": 1.00, "remainHoursAfter": -1.00, "changed": true }],
  "warning": [{ "studentId": 4, "message": "剩余课时不足" }]
}
```

### 错误码

| code | HTTP | 场景 |
|---|---|---|
| `INVALID_CREDENTIALS` | 401 | 用户名或密码错误 |
| `UNAUTHORIZED` | 401 | 缺 token / token 过期 |
| `FORBIDDEN` | 403 | 越权 |
| `FORBIDDEN_ATTENDANCE_OVERRIDE` | 403 | 老师把 LEAVE 改 PRESENT |
| `VALIDATION_ERROR` | 400 | 参数校验失败（details 逐字段） |
| `ATTENDANCE_INVALID` | 400 | 点名项非法（整批回滚） |
| `TEACHER_TIME_CONFLICT` | 400 | 老师时间冲突 |
| `FIELD_NOT_ALLOWED` | 400 | PATCH 学员带余额字段 |
| `LEAVE_DUPLICATED` | 409 | 重复/重叠请假 |
| `LEAVE_ALREADY_HANDLED` | 409 | 并发审批 / 已处理 |
| `LEAVE_CONFLICT_ATTENDED` | 409 | 已到课仍试图通过请假 |
| `LESSON_CANCELLED` | 409 | 对已取消课次点名/请假 |
| `CONCURRENT_MODIFICATION` | 409 | 余额乐观锁冲突 |
| `ACCOUNT_EXISTS` / `USERNAME_TAKEN` | 409 | 重复开账号 / 登录名占用 |
| `ALREADY_IN_CLAZZ` / `NOT_IN_CLAZZ` | 409 | 入班/退班状态冲突 |
| `STUDENT_DISABLED` | 409 | 停用学员入班/点名 |
| `COURSE_TYPE_REQUIRED` | 400 | 充课时/调账未指定课程（`courseTypeId`） |
| `COURSE_TYPE_NOT_FOUND` | 400 | 课程不存在 |

---

## 7.1 课时分账（D29）：英语和数学是两个课时包

**旧模型的问题**：`student.remain_hours` 是一个池子，所有课程共用。周小燕同时上数学和英语，数学课扣 1、英语课扣 2，都从同一笔 8 课时里出——月底答不出「她数学还剩几节」。

**现模型**：一个学员 × 一门课程 = 一个课时包。

```sql
-- 课程 = course_type（数学小班 / 英语一对一），是分账的维度
SELECT student_id, course_type_id, total_hours, remain_hours
FROM student_course_hours;   -- 唯一键 (student_id, course_type_id)
```

| 口径 | 规则 |
|---|---|
| 分账维度 | 上课类型 `course_type`（= 课程）。同一课程不同班级共用同一个包 |
| `student.total_hours/remain_hours` | **降级为汇总冗余**，由 `CourseHoursService` 维护，勿手工改 |
| 充值 / 调账 | 必须传 `courseTypeId`，未传 → 400 `COURSE_TYPE_REQUIRED` |
| 点名扣课时 | 按「课次 → `lesson.course_type_id` 快照」找对应包，只扣该课程 |
| 手工课消登记 | 扣「班级所属课程」的包 |
| 取消课次冲正 | 加回该课次的课程包 |
| 余额为负 | 允许（老师上课不能被卡住），只返回 `warning` |
| 没有该课程的包 | 自动建一个 0/0 空包，保证流水一定有落点 |
| 并发安全 | 一律 SQL 侧原子增量 `remain_hours = remain_hours + ?`，**天然无丢失更新**，不再需要原来的乐观锁重试 |
| 课时不足判定 | 按**课程包**判（`remain < 4`），不按汇总判——否则「数学 0、英语 20」会被汇总掩盖 |
| 月度净消耗 | 按**课次日期**归月（D30），不按流水写入时间——否则「今天补点名上周的课」会把上月的消耗算进本月 |
| **单价与金额（D31）** | `course_type.unit_price` 为挂牌价；充值时默认取此价、可当次改；包上记 `total_amount`；**加权均价 = total_amount / total_hours**，涨价不影响已充课时；**剩余折合金额 = 剩余课时 × 加权均价**（负 = 欠费） |
| **列表不可合并（D31）** | 一个课时包一行，**不提供学员级「累计充值 / 剩余合计」**——数学 1 课时与英语 1 课时不同质，相加无意义；无课时包的学员也占一行 |

### 课次必须快照课程

`lesson.course_type_id` 在排课时从班级取快照。原因和 `deduct_hours` 一样：管理员事后改了班级的课程类型，不能让历史课次改去扣另一个包。

### 流水也带课程

`hour_ledger.course_type_id` 记录这笔变动落在哪个包上；`balance_after` 的含义随之变成「**该课程包**变动后余额」。前端展示 `courseTypeName`。

```json
// POST /api/v1/students/5/actions/top_up
{ "courseTypeId": 2, "hours": 3, "remark": "续英语" }
→ { "totalHours": 11.0, "remainHours": 8.0,
    "hoursSummary": "数学小班 4 · 英语一对一 4",
    "packages": [{ "courseTypeName": "数学小班", "remainHours": 4.0 },
                 { "courseTypeName": "英语一对一", "remainHours": 4.0 }] }
```

---

### 单价与金额：涨价不会把老课时一起涨价

```sql
-- 充 10 课时 @100 → 充 5 课时 @200
student_course_hours: total_hours 15, total_amount 2000
加权均价 = 2000 / 15 = 133.33 元/课时     -- 不是 200
剩余 12 课时 → 折合 12 × 133.33 = 1599.96 元
```

为什么用加权平均而不是「包上一个单价字段」：一个包可能被多次充值（老价+新价混合），
只存一个价就得在涨价时覆写历史，账面金额对不上。加权均价三行 SQL 就能自洽。

充值时 `hour_ledger` 同时记 `amount`（本笔金额）与 `unit_price`（本笔单价快照），
扣课时与冲正 `amount = 0`——流水里能直接看出「哪次收了多少钱」。

---

---

## 7.2 审计接口

| 方法 | 路径 | 角色 | 说明 |
|---|---|---|---|
| GET | `/api/v1/operation-logs?targetType&targetId&limit` | ADMIN | 查 `operation_log`（请假改判 / 取消课次 / 调账） |
| GET | `/api/v1/students/{id}/calendar?month=yyyy-MM` | 全部（按权限） | 学员月度日历：档案 + 月度汇总 + 每日考勤明细 |
| GET | `/api/v1/students/{id}/classes` | 全部（按权限） | 学员在班班级 + 生效扣课时（手工课消选班） |
| GET | `/api/v1/students/{id}/course-hours` | 全部（按权限） | **学员各课程课时包**（充课时弹窗 / 详情页用） |
| GET | `/api/v1/students/package-rows` | 全部（按权限） | **学员列表：一个课时包一行**（D31，含单价、加权均价、剩余折合金额；学员维度分页） |
| POST | `/api/v1/students/{id}/actions/manual-consume` | ADMIN | **手工课消登记**（补课/临时课/补录），造课次+考勤+CONSUME 流水 |

### 手工课消登记（D28）

场景：学员上了课但没排课/没点名（补课、临时插课、老师忘点名后补录）。

```json
POST /api/v1/students/1/actions/manual-consume
{ "clazzId": 1, "lessonDate": "2026-11-05", "startTime": "19:00:00",
  "endTime": "20:00:00", "deductHours": null, "remark": "周三补课" }
→ { "lessonId":13, "deductHours":1.0, "remainHoursAfter":18.0, "warning":[] }
```

它做了什么（同一事务）：造临时课次 `SCHEDULED` → 写 `attendance=PRESENT` → 乐观锁扣余额 → 写 `CONSUME` 流水 → 写 `operation_log(MANUAL_CONSUME)` → 按点名同口径做 DONE 判定。

因此：**日历能看到这节课、到课率算它、净消耗算它**，三份报表口径一致。

约束：

- 学员在该时刻必须在该班，否则 400 `NOT_IN_CLAZZ_AT_DATE`
- 同班级+同日+同开始时间+同学员重复提交 → 409 `DUPLICATE_CONSUME`（防双击）
- 不做老师时间冲突校验（补录允许与既有课次重叠）
- `total_hours`（累计充值）不变，只减 `remain_hours`；余额不足只返回 `warning`，允许为负
- 扣课时优先级：请求值 > 班级覆盖值 > 上课类型默认值
- 仅 ADMIN；老师只能走点名

### 学员月度日历口径（D27）

- 从 `attendance` 出发，只取 `lesson.status <> 'CANCELLED'` 的记录
- 只渲染 **到课 / 缺勤 / 请假** 三态；未点名的课次不进日历
- 请假是区间，无课则无考勤 → 「请假覆盖但当天没课」不渲染
- 月度净消耗按流水时间统计（`type IN ('CONSUME','REVERSAL')`）
- 权限：管理员全部 / 老师本班学员 / 学员本人（其他人 403）
- 返回 `days` 只包含有记录的日子，前端按月渲染空格；无记录的月份返回 `days: []`

### 学员详情页（前端）

`views/shared/StudentDetail.vue`，三角色复用，四个区块：档案卡、月度汇总+日历、课时流水、个人统计。入口：

| 角色 | 入口 |
|---|---|
| 管理员 | 学员管理 → 「日历档案」→ `/admin/students/:id` |
| 老师 | 本班学员 → 「日历档案」→ `/teacher/students/:id` |
| 学员 | 侧栏「我的档案与日历」→ `/student/profile` |

---

## 7.3 课时包售后：有效期 / 待补课时 / 退费（D32–D34）

> 三件事的共同点：**都涉及“钱和承诺”，所以都要留痕、可追溯、可审批**。

### 7.3.1 有效期（D32）

| 场景 | 行为 |
|---|---|
| 充课时不传 `validMonths` | 默认 **12 个月**：`expire_date = 今天 + 12 个月` |
| 传 `validMonths: 0` | **永久有效**（`expire_date = NULL`） |
| 提前续费 | 取 `MAX(原到期日, 今天 + N 个月)`，早续不吃亏 |
| 原本就是永久包再续费 | 仍永久（不会缩成 12 个月） |
| 到期之后 | `expired=true`、可用课时=0、**扣课时返回 409 `PACKAGE_EXPIRED`**；`remain_hours` 保留，**仍可退费** |

`GET /students/{id}/course-hours` 每项多了 4 个派生字段：
`expireDate` / `expired` / `daysToExpire` / `availableHours`（不落库，服务层算）。

> 为什么“过期”只拦扣课时、不拦退费：
> “过期作废”属于加重消费者负担的格式条款，判例里常被判无效（参（2024）辽02民终7078号）。
> 所以系统里过期 = 不能再消课，但账上那笔钱依旧认。

### 7.3.2 待补课时（D33）

请假审批通过 → 为每个受影响的课次生成一张凭证：

```json
{ "id": 1, "courseTypeId": 2, "courseTypeName": "英语一对一",
  "sourceLessonId": 51, "sourceLessonDate": "2026-11-05",
  "hours": 1.0, "status": "OPEN", "expireDate": "2027-05-10" }
```

- 手工课消带上 `makeupCreditId` → **不扣课时**，凭证置 `USED`
- 请假被改判驳回 → 仍 `OPEN` 的凭证自动 `VOID`
- 端点：`GET /students/{id}/makeup-credits?status=OPEN`
- 一张凭证只能核销一次，也只能补**同一门课程**

### 7.3.3 退费（D34）

```
① 申请  POST /students/{id}/actions/refund     → PENDING，不动账
② 审批  POST /refunds/{id}/actions/approve     → 必须带 confirmPassword
③ 驳回  POST /refunds/{id}/actions/reject
      GET  /refunds?studentId=&status=&offset=&limit=
```

审批通过后**三账同冲**（`total_hours` / `total_amount` / `remain_hours`），
所以加权均价不变、剩余折合金额继续自洽：

| 动作 | total_hours | total_amount | remain_hours | 加权均价 | 剩余折合 |
|---|---|---|---|---|---|
| 充 4 课时 @100 | 4 | 400 | 4 | 100 | 400 |
| 退 2 课时 | 2 | 200 | 2 | **100** | **200** |

`hour_ledger` 新增 `type='REFUND'`，**不计入净消耗**（净消耗只算 `CONSUME`/`REVERSAL`）。

⚠️ 密码错 → 403 `INVALID_PASSWORD` 且**零副作用**（课时、流水都不动）——这条有专门的 e2e 用例守着。

---

## 7.4 排课跳过法定节假日（D35）

批量排课默认**自动跳过** `holiday` 表里的法定节假日，避免“每周六上课”把元旦/春节也排进去。

| 场景 | 行为 |
|---|---|
| 不传 `skipHolidays` | **默认跳过**（符合实际业务）|
| 传 `skipHolidays: false` | 节假日照样排课 |
| 区间内上课日全是节假日 | 400 `ALL_ON_HOLIDAY`，并告诉你具体是哪几天（**不静默生成 0 节**）|

当前库里的节假日（`holiday` 表，4 条）：元旦 2027-01-01~03、春节 2027-02-06。
要增删节假日直接维护这张表：

```sql
INSERT INTO holiday (holiday_date, name, created_at) VALUES ('2027-05-01', '劳动节', NOW());
```

验收脚本：`python scripts\verify-d35.py`（5/5）—— 跨元旦排周六只生成 1 节、关掉开关后能排 2 节、全落在假日时报 400。

---

## 8. 关键业务规则（实现落地）
|---|---|
| 应到名单 | `clazz_student` 按 `joined_at <= 课次开始时间 < left_at(或 NULL)` 时间窗计算，退班后历史不失真 |
| 扣课时唯一入口 | 点名 `PRESENT`：按课次课程包原子增量 `remain_hours = remain_hours - ?` + `CONSUME` 流水 |
| **课时分账（D29）** | 一个学员 × 一门课程 = 一个课时包（`student_course_hours`）；余额、流水、日历、统计均按课程可追溯；学员汇总字段由 `CourseHoursService` 统一维护 |
| 幂等 | 已 `PRESENT` 再提交 `PRESENT` 不重复扣 |
| 冲正 | `PRESENT → ABSENT/LEAVE` 写 `REVERSAL` 流水并加回余额；取消课次事务内批量冲正 |
| 取消课次 | 先冲正全部 PRESENT，再置 `CANCELLED`，考勤保留，统计一律过滤 `CANCELLED` |
| 净消耗 | `SUM(-change_hours) WHERE type IN ('CONSUME','REVERSAL')`（冲正后自动扣回，避免虚高） |
| 到课率 | `PRESENT/(PRESENT+ABSENT)`，请假单列请假率，分母 0 返回 `null` |
| 请假防重 | 同课次或日期区间重叠且状态为 PENDING/APPROVED → 409 |
| 审批/改判 | 乐观锁 `WHERE status=?`，0 行 → 409；改判仅 ADMIN 且写 `operation_log` |
| 余额写保护 | `PATCH /students/{id}` 带 `remainHours/totalHours` → 400 |
| 阈值 | `app.low-hours-threshold: 4`（配置项，按课时） |

---

| **课时包有效期（D32）** | 充值写 `expire_date`（不传=12 个月，0=永久，续费取 `MAX(原到期日, 今天+N 月)`）；到期后不可扣课时（409 `PACKAGE_EXPIRED`），但剩余课时**仍可退费** |
| **待补课时（D33）** | 请假通过 → 每课次生成 `OPEN` 凭证；补课核销**不扣课时**；请假驳回则凭证 `VOID`；一张只能核销一次、只能同课程 |
| **退费（D34）** | 申请只落单不动账；审批需二次校验登录密码；通过后 `total_hours`/`total_amount`/`remain_hours` 三账同冲，`REFUND` 流水**不计入净消耗** |

## 9. 一键启动 + 自动自测


双击根目录的 **`一键启动并自测.bat`**，它会依次：检查/启动 MySQL → 编译后端 → 启动后端 → 跑接口自测 → 构建前端。

也可分开跑：

```bat
cd /d course-mgmt
python scripts\verify.py           :: 主自测；需后端已在 8082 运行；结果写入 scripts\自测结果.md
python scripts\verify-d32-d34.py    :: D32–D34 专项（23 条）：有效期 / 待补课时 / 退费
```

D32–D34 专项（`verify-d32-d34.py`，**23/23 通过**）：

| 分组 | 验证点 |
|---|---|
| D32 有效期（6） | `validMonths=12` → 到期日 = 今天+12 月；`0` → 永久；过期后 `available=0` 但 `remain` 保留；过期包点名 409 `PACKAGE_EXPIRED`；续费激活后可点名 |
| D33 待补课时（6） | 请假通过余额不变；自动生成 1 张 `OPEN` 凭证；用凭证补课**余额不变**且 `deductHours=0`；凭证转 `USED` 并记课次；重复核销 409；请假改判驳回 → 凭证 `VOID` |
| D34 退费（11） | 申请单价=加权均价、金额正确、`PENDING`；申请阶段不动账；错密码 403 且零副作用；通过后三账同冲、均价不变；**不计入净消耗**；`REFUND` 流水 -2/-200；超额 409；驳回不记账 |

覆盖的 56 条用例：三角色登录、错误密码 401、角色隔离 403、上课类型 CRUD 与重名 409、老师/学员建档与开账号（含重复 409、新账号可登）、充课时未选课程 400、**充课时与 TOP_UP 流水（挂课程）**、**两门课程包余额独立**、**学员课时包接口**、**列表摘要**、班级创建与入班/重复入班、批量排课与快照、老师时间冲突 400、应到名单、PRESENT 扣课时、**流水带课程维度**、**点名只扣课次所属课程**、重复点名幂等、改 ABSENT 冲正、已到课不得请假、未点名可请假、重复请假 409、本班老师审批、审批后考勤 LEAVE 且不扣费、余额字段写保护 400、调账不影响 total 与净消耗、取消课次冲正与拒绝点名、看板与个人统计口径、越权查看统计 403、改判写审计日志。

---

## 9.2 界面级端到端测试（Playwright，13 个用例）

接口自测只能证明“后端对”，不能证明“页面把对的东西展示对了”。
`e2e/` 里是一套真实浏览器测试（用系统 Edge，不下载 Chromium）：

```bat
run-e2e.bat            :: 根目录双击，或 cd e2e && npx playwright test
```

覆盖的是**只有界面层才看得见**的约定：

| 用例 | 验什么 |
|---|---|
| 01-auth（5） | 未登录弹回登录页、错密码、管理员 9 项菜单、老师 4 项且默管理地址被重定向、退出清 token |
| 02-student-packages（2） | **一个课时包一行**：第一行 5 个 `rowspan=2`、第二行只剩 5 格；表头无「剩余合计/累计充值」；两门课单价不同；无包学员仍占一行 |
| 03-topup（1） | 选课程自动带出单价、填 2 课时实时算 `¥400.00`、提交后**只该课程**变动、流水带 TOP_UP+金额 |
| 04-calendar（1） | 档案卡两门课各自「剩 N 课时·单价·折合金額」、月度汇总、三态图例、流水金额列 |
| 05-teacher-attendance（1） | 点名页显示**本课所属课程**余额；提交后数学 −1、英语不变；**重复提交幂等** |
| 06-manual-consume（1） | 手工课消弹窗自动带出「扣哪个课程包」；登记后只扣该课程；日历能查到这次补课 |
| 07-student-role（1） | 学员菜单 6 项无管理入口；首页/档案/统计均按课程分开展示 |
| 08-validity-refund（1） | 档案页三区块（有效期 / 待补课时 / 退费单）；到期日列有值；**退费申请不动账 → 密码错则零副作用 → 密码对才扣账** |

设计要点：

- **数据隔离**：`global-setup.ts` 用真实 API 造 `E2E学员_<时间戳>` / `E2E无包_` / `E2E数学班_`（只放一个学员），不碰种子数据，**可反复跑**
- **交叉核对**：每个断言都拿 UI 显示值去和后端 `GET /students/{id}/course-hours` 对比，因此**用例不依赖执行顺序**
- **证据留存**：失败自动保存截图 + trace（`npx playwright show-trace`）+ HTML 报告
- **清理**：`sql/cleanup-e2e.sql`

明细与坑位记录见 **`e2e/README.md`**。

> 最近一次全量实测：**13/13 通过，53.2s**（Edge 无头，串行；含 D32–D34 的退费用例）。
>
> 注：`global-setup.ts` 现在**自己建** `E2E数学` / `E2E英语` 两门课程，不再依赖种子课程名——
> 换种子、改班级都不会让 e2e 挂。
> 开发这组用例时它真的拓出了 3 个问题：流水接口漏返回 `amount/unitPrice`、
> 手工课消弹窗的「扣哪个课程包」被误置空、以及上一轮遗留课次占位导致的排课冲突。

---

## 10. 已知状态


- 数据库：15 张表。重建执行 `sql\init.bat`
- 后端端口 `8082`，前端端口 `5175`
- 接口自测：`scripts/verify.py`，明细见 `scripts/自测结果.md`
- 自测产生的数据可用 `sql/cleanup-test-data.sql` 清理；界面测试数据用 `sql/cleanup-e2e.sql`

### 踩坑记录（后来者必读）

| 坑 | 表现 | 解决 |
|---|---|---|
| `.bat` 编码 | 写成 UTF-8 时 `cmd.exe` 按 GBK 解析，中文注释字节打碎，脚本静默退出 | **必须保存为 GBK + CRLF** |
| `set /p` 读 classpath | 只读第一行且有 1023 字符上限，classpath 6KB 被截空 → `NoClassDefFoundError` | 改用 `for /f "usebackq delims="` 读取 |
| 离线仓库缺插件 | 无 `spring-boot-maven-plugin:2.7.18`，`spring-boot:run` 不可用 | `java -cp` 直启（`run.bat`） |
| 离线仓库缺 protobuf | mysql-connector 8.0.29 传递引入 `protobuf-java` 缺失 | `<exclusions>` 排除（X DevAPI 才需要） |
| MyBatis 手写 SQL 多值 | `WHERE IN` 拼接与 `&lt;` 转义 | 统计/跟进查询已在 XML 中转义验证 |
