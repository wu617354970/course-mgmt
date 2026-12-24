/**
 * @file system-architecture-mindmap-data.js
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 课程管理系统架构思维导图节点数据，覆盖业务主链路、三角色页面、技术分层与账本规则
 * @updateTime 2026-12-23
 */

/**
 * 架构树：中心、模块、页面、能力、规则
 */
window.FD_MINDMAP_TREE = {
  id: "root",
  label: "课程管理系统",
  sub: "单校区培训机构：排课、点名、扣课时、请假、流水、统计",
  type: "root",
  children: [
    {
      id: "pipeline",
      label: "业务主链路",
      type: "module",
      side: "left",
      color: "#1e3a5f",
      children: [
        {
          id: "pipe-master",
          label: "1 基础档案",
          type: "page",
          children: [
            { id: "pipe-type", label: "上课类型：扣课时与单价", type: "ability" },
            { id: "pipe-teacher", label: "老师档案与所属公司", type: "ability" },
            { id: "pipe-student", label: "学员档案与登录账号", type: "ability" },
            { id: "pipe-class", label: "班级绑定课程和老师", type: "ability" },
          ],
        },
        {
          id: "pipe-enroll",
          label: "2 入班与课时包",
          type: "page",
          children: [
            { id: "pipe-join", label: "入班退班记时间窗", type: "ability" },
            { id: "pipe-topup", label: "按课程充值生成课时包", type: "ability" },
            { id: "pipe-expire", label: "课时包可设到期日", type: "ability" },
          ],
        },
        {
          id: "pipe-schedule",
          label: "3 排课",
          type: "page",
          children: [
            { id: "pipe-batch", label: "按星期批量生成课次", type: "ability" },
            { id: "pipe-holiday", label: "默认跳过法定节假日", type: "ability" },
            { id: "pipe-snap", label: "课次快照扣课时和课程", type: "formula" },
          ],
        },
        {
          id: "pipe-attend",
          label: "4 点名扣课时",
          type: "page",
          children: [
            { id: "pipe-roster", label: "按课次开始时刻算应到名单", type: "formula" },
            { id: "pipe-present", label: "到课扣对应课程课时包", type: "ability" },
            { id: "pipe-idem", label: "重复提交同一状态保持幂等", type: "ability" },
          ],
        },
        {
          id: "pipe-leave",
          label: "5 请假与补课",
          type: "page",
          children: [
            { id: "pipe-apply", label: "按课次或日期区间请假", type: "ability" },
            { id: "pipe-review", label: "老师或管理员审批改判", type: "ability" },
            { id: "pipe-makeup", label: "通过后生成补课凭证", type: "ability" },
          ],
        },
        {
          id: "pipe-money",
          label: "6 账本与售后",
          type: "page",
          children: [
            { id: "pipe-ledger", label: "充值消耗冲正调账退费流水", type: "ability" },
            { id: "pipe-refund", label: "退费先申请再审批冲账", type: "ability" },
            { id: "pipe-stats", label: "课消、到课率、低课时预警", type: "ability" },
          ],
        },
      ],
    },
    {
      id: "layers",
      label: "技术分层",
      type: "module",
      side: "left",
      color: "#24507a",
      children: [
        {
          id: "layer-fe",
          label: "前端 Vue 3",
          type: "page",
          children: [
            { id: "fe-vite", label: "Vite 开发服务 5175", type: "ability" },
            { id: "fe-router", label: "Hash 路由与角色守卫", type: "ability" },
            { id: "fe-pinia", label: "Pinia 保存登录态", type: "ability" },
            { id: "fe-http", label: "Axios 自动带 Token", type: "ability" },
            { id: "fe-ui", label: "Element Plus 页面组件", type: "ability" },
          ],
        },
        {
          id: "layer-be",
          label: "后端 Spring Boot",
          type: "page",
          children: [
            { id: "be-ctrl", label: "Controller 只接参数和鉴权声明", type: "ability" },
            { id: "be-svc", label: "Service 承载规则和事务", type: "ability" },
            { id: "be-mapper", label: "Mapper 接口加 XML 写 SQL", type: "ability" },
            { id: "be-port", label: "本地端口 8082", type: "ability" },
          ],
        },
        {
          id: "layer-db",
          label: "MySQL 8",
          type: "page",
          children: [
            { id: "db-name", label: "库名 course_mgmt", type: "ability" },
            { id: "db-tables", label: "15 张业务表", type: "ability" },
            { id: "db-nofk", label: "不建外键，由应用层保证", type: "formula" },
          ],
        },
        {
          id: "layer-run",
          label: "运行入口",
          type: "page",
          children: [
            { id: "run-local", label: "本地 Vite 把 /api 转到 8082", type: "ability" },
            { id: "run-prod", label: "生产由 Nginx 托管静态页并反代 API", type: "ability" },
            { id: "run-base", label: "生产基路径 /course-mgmt/", type: "ability" },
          ],
        },
      ],
    },
    {
      id: "auth",
      label: "登录与会话",
      type: "module",
      side: "left",
      color: "#5b6b78",
      children: [
        {
          id: "auth-login",
          label: "登录页",
          type: "page",
          children: [
            { id: "auth-form", label: "用户名密码登录", type: "ability" },
            { id: "auth-bcrypt", label: "后端 BCrypt 校验密码", type: "ability" },
            { id: "auth-jwt", label: "签发 JWT，有效期 8 小时", type: "ability" },
            { id: "auth-store", label: "Token 存在 localStorage", type: "ability" },
          ],
        },
        {
          id: "auth-guard",
          label: "请求守卫",
          type: "page",
          children: [
            { id: "auth-fe", label: "前端无 Token 回登录页", type: "ability" },
            { id: "auth-int", label: "后端拦截器验签并写入 ThreadLocal", type: "ability" },
            { id: "auth-role", label: "@RequireRole 不匹配返回 403", type: "ability" },
            { id: "auth-401", label: "401 清登录态并跳登录", type: "ability" },
            { id: "auth-note", label: "前端守卫只改善体验，安全边界在后端", type: "formula" },
          ],
        },
      ],
    },
    {
      id: "roles",
      label: "角色与数据范围",
      type: "module",
      side: "left",
      color: "#3d4a46",
      children: [
        {
          id: "role-admin",
          label: "管理员 ADMIN",
          type: "page",
          children: [
            { id: "role-admin-all", label: "全模块读写", type: "ability" },
            { id: "role-admin-att", label: "可代点名、改判请假", type: "ability" },
            { id: "role-admin-money", label: "充值、调账、退费审批", type: "ability" },
          ],
        },
        {
          id: "role-teacher",
          label: "老师 TEACHER",
          type: "page",
          children: [
            { id: "role-t-lesson", label: "只看自己授课课次", type: "ability" },
            { id: "role-t-stu", label: "本班学员只读", type: "ability" },
            { id: "role-t-leave", label: "只审批排给自己的请假", type: "ability" },
          ],
        },
        {
          id: "role-student",
          label: "学员 STUDENT",
          type: "page",
          children: [
            { id: "role-s-self", label: "只看本人课表档案流水", type: "ability" },
            { id: "role-s-leave", label: "提交本人请假", type: "ability" },
          ],
        },
      ],
    },
    {
      id: "ledger-rules",
      label: "课时账本规则",
      type: "module",
      side: "left",
      color: "#8a5a2b",
      children: [
        {
          id: "rule-pack",
          label: "分课程课时包",
          type: "page",
          children: [
            { id: "rule-pack-1", label: "一个学员一门课一个包", type: "formula" },
            { id: "rule-pack-2", label: "student 汇总字段由服务层同步", type: "formula" },
            { id: "rule-pack-3", label: "均价 = 累计金额 ÷ 累计课时", type: "formula" },
          ],
        },
        {
          id: "rule-write",
          label: "写账约束",
          type: "page",
          children: [
            { id: "rule-w1", label: "余额变动必须写 hour_ledger", type: "formula" },
            { id: "rule-w2", label: "冲正追加 REVERSAL，不删旧流水", type: "formula" },
            { id: "rule-w3", label: "过期课时包不可扣课时", type: "formula" },
            { id: "rule-w4", label: "取消课次保留考勤，统计时过滤", type: "formula" },
          ],
        },
      ],
    },
    {
      id: "admin",
      label: "管理员工作台",
      type: "module",
      side: "right",
      color: "#2f5d8c",
      children: [
        {
          id: "admin-dash",
          label: "首页看板",
          type: "page",
          children: [
            { id: "ad-kpi", label: "今日课次、待审请假、低课时", type: "ability" },
            { id: "ad-jump", label: "跳转排课点名请假学员", type: "ability" },
          ],
        },
        {
          id: "admin-type",
          label: "上课类型",
          type: "page",
          children: [
            { id: "ad-type-crud", label: "新增编辑停用", type: "ability" },
            { id: "ad-type-price", label: "默认扣课时与单价", type: "ability" },
          ],
        },
        {
          id: "admin-teacher",
          label: "老师管理",
          type: "page",
          children: [
            { id: "ad-t-crud", label: "档案维护，公司必填", type: "ability" },
            { id: "ad-t-acc", label: "开通登录账号", type: "ability" },
          ],
        },
        {
          id: "admin-student",
          label: "学员管理",
          type: "page",
          children: [
            { id: "ad-s-crud", label: "新增编辑开通账号", type: "ability" },
            { id: "ad-s-top", label: "按课程充课时", type: "ability" },
            { id: "ad-s-adj", label: "调账、登记上课、改流水", type: "ability" },
            { id: "ad-s-detail", label: "进入日历档案与退费", type: "ability" },
          ],
        },
        {
          id: "admin-class",
          label: "班级管理",
          type: "page",
          children: [
            { id: "ad-c-crud", label: "绑定课程与授课老师", type: "ability" },
            { id: "ad-c-join", label: "入班、改入班时间、退班", type: "ability" },
          ],
        },
        {
          id: "admin-lesson",
          label: "排课管理",
          type: "page",
          children: [
            { id: "ad-l-batch", label: "批量排课可改授课老师", type: "ability" },
            { id: "ad-l-edit", label: "改期换老师", type: "ability" },
            { id: "ad-l-cancel", label: "取消课次并冲正课时", type: "ability" },
            { id: "ad-l-del", label: "删除排错课次并清理关联", type: "ability" },
          ],
        },
        {
          id: "admin-attend",
          label: "代点名",
          type: "page",
          children: [
            { id: "ad-a-filter", label: "按班级老师公司状态筛选", type: "ability" },
            { id: "ad-a-mark", label: "到课或缺勤，请假可改为到课", type: "ability" },
          ],
        },
        {
          id: "admin-leave",
          label: "请假审批",
          type: "page",
          children: [
            { id: "ad-lv-all", label: "审批全部请假并可改判", type: "ability" },
            { id: "ad-lv-back", label: "点名后补请假通过会冲正课时", type: "ability" },
          ],
        },
        {
          id: "admin-stats",
          label: "统计看板",
          type: "page",
          children: [
            { id: "ad-st-1", label: "在册人数与近 7 天课消", type: "ability" },
            { id: "ad-st-2", label: "班级到课率", type: "ability" },
          ],
        },
      ],
    },
    {
      id: "teacher",
      label: "老师工作台",
      type: "module",
      side: "right",
      color: "#2b6b66",
      children: [
        {
          id: "teacher-dash",
          label: "我的首页",
          type: "page",
          children: [
            { id: "t-kpi", label: "今日课次与待审请假", type: "ability" },
            { id: "t-go", label: "从今日课次进入点名", type: "ability" },
          ],
        },
        {
          id: "teacher-lesson",
          label: "我的课表",
          type: "page",
          children: [
            { id: "t-l-filter", label: "按日期类型班级筛选", type: "ability" },
            { id: "t-l-att", label: "未取消课次进入点名", type: "ability" },
          ],
        },
        {
          id: "teacher-attend",
          label: "点名页（下钻）",
          type: "page",
          children: [
            { id: "t-a-roster", label: "应到名单与剩余课时", type: "ability" },
            { id: "t-a-opt", label: "只能选到课或缺勤", type: "ability" },
            { id: "t-a-leave", label: "已请假学员锁定为请假", type: "ability" },
          ],
        },
        {
          id: "teacher-leave",
          label: "请假审批",
          type: "page",
          children: [
            { id: "t-lv-own", label: "只处理排给自己的请假", type: "ability" },
            { id: "t-lv-act", label: "通过或驳回", type: "ability" },
          ],
        },
        {
          id: "teacher-stu",
          label: "本班学员",
          type: "page",
          children: [
            { id: "t-s-ro", label: "只读查看课时包", type: "ability" },
            { id: "t-s-cal", label: "进入学员日历档案", type: "ability" },
          ],
        },
      ],
    },
    {
      id: "student",
      label: "学员工作台",
      type: "module",
      side: "right",
      color: "#3d6f99",
      children: [
        {
          id: "student-dash",
          label: "我的首页",
          type: "page",
          children: [
            { id: "s-pack", label: "课时包余额", type: "ability" },
            { id: "s-next", label: "未来两周课表", type: "ability" },
          ],
        },
        {
          id: "student-profile",
          label: "我的档案与日历",
          type: "page",
          children: [
            { id: "s-cal", label: "月历查看出勤", type: "ability" },
            { id: "s-hours", label: "分课程余额与流水", type: "ability" },
          ],
        },
        {
          id: "student-lesson",
          label: "我的课表",
          type: "page",
          children: [
            { id: "s-l-filter", label: "按日期类型班级老师筛选", type: "ability" },
          ],
        },
        {
          id: "student-leave",
          label: "我的请假",
          type: "page",
          children: [
            { id: "s-lv-one", label: "按课次请假，点名后也可补请", type: "ability" },
            { id: "s-lv-range", label: "按日期区间请假须选班级", type: "ability" },
          ],
        },
        {
          id: "student-ledger",
          label: "课时流水",
          type: "page",
          children: [
            { id: "s-lg-filter", label: "按时间课程类型流水类型过滤", type: "ability" },
          ],
        },
        {
          id: "student-stats",
          label: "我的统计",
          type: "page",
          children: [
            { id: "s-st-1", label: "分课程课时包", type: "ability" },
            { id: "s-st-2", label: "到课率与请假率", type: "ability" },
          ],
        },
      ],
    },
    {
      id: "data",
      label: "数据模型",
      type: "module",
      side: "right",
      color: "#5b4b8a",
      children: [
        {
          id: "data-account",
          label: "账号与档案",
          type: "page",
          children: [
            { id: "tb-user", label: "user 登录账号", type: "ability" },
            { id: "tb-teacher", label: "teacher 老师档案", type: "ability" },
            { id: "tb-student", label: "student 学员汇总余额", type: "ability" },
          ],
        },
        {
          id: "data-course",
          label: "课程与班级",
          type: "page",
          children: [
            { id: "tb-type", label: "course_type 上课类型", type: "ability" },
            { id: "tb-clazz", label: "clazz 班级", type: "ability" },
            { id: "tb-cs", label: "clazz_student 入班时间窗", type: "ability" },
            { id: "tb-holiday", label: "holiday 节假日", type: "ability" },
          ],
        },
        {
          id: "data-teach",
          label: "上课过程",
          type: "page",
          children: [
            { id: "tb-lesson", label: "lesson 课次快照", type: "ability" },
            { id: "tb-att", label: "attendance 考勤", type: "ability" },
            { id: "tb-leave", label: "leave_request 请假单", type: "ability" },
          ],
        },
        {
          id: "data-money",
          label: "课时与售后",
          type: "page",
          children: [
            { id: "tb-pack", label: "student_course_hours 课时包", type: "ability" },
            { id: "tb-ledger", label: "hour_ledger 流水", type: "ability" },
            { id: "tb-makeup", label: "makeup_credit 补课凭证", type: "ability" },
            { id: "tb-refund", label: "refund 退费单", type: "ability" },
            { id: "tb-log", label: "operation_log 审计日志", type: "ability" },
          ],
        },
      ],
    },
    {
      id: "backend-mods",
      label: "后端模块",
      type: "module",
      side: "right",
      color: "#4d6274",
      children: [
        {
          id: "be-sec",
          label: "安全与公共",
          type: "page",
          children: [
            { id: "be-jwt", label: "JwtUtil 手写 HS256", type: "ability" },
            { id: "be-ctx", label: "UserContext 请求结束必须清理", type: "ability" },
            { id: "be-err", label: "统一异常与分页结构", type: "ability" },
          ],
        },
        {
          id: "be-biz",
          label: "核心业务服务",
          type: "page",
          children: [
            { id: "be-hours", label: "CourseHoursService 课时包唯一写入口", type: "ability" },
            { id: "be-att", label: "AttendanceService 点名扣课时", type: "ability" },
            { id: "be-leave", label: "LeaveService 审批与副作用", type: "ability" },
            { id: "be-refund", label: "RefundService 两阶段退费", type: "ability" },
            { id: "be-perm", label: "PermissionService 本班范围判定", type: "ability" },
          ],
        },
      ],
    },
  ],
};
