# -*- coding: utf-8 -*-
"""
种子数据完整性核验：不只看行数，查「账对不对、名单对不对、引用有没有断」。
跑法：py scripts\\seed-check.py
"""
import subprocess
import sys

MYSQL = r"H:\mysql8.4\bin\mysql.exe"
DB = ["-h127.0.0.1", "-P3306", "-ucourse", "-pcourse123",
      "--default-character-set=utf8mb4", "course_mgmt", "-N", "-B"]
PASS, FAIL, WARN = [], [], []


def q(sql):
    r = subprocess.run([MYSQL] + DB + ["-e", sql], capture_output=True, text=True,
                       encoding="utf-8", errors="replace")
    if r.returncode != 0:
        raise RuntimeError(r.stderr)
    out = (r.stdout or "").strip()
    return [line.split("\t") for line in out.split("\n")] if out else []


def check(name, ok, detail=""):
    (PASS if ok else FAIL).append(name)
    print(("[PASS] " if ok else "[FAIL] ") + name + ("" if ok else "   <- " + str(detail)[:300]))


def warn(msg):
    WARN.append(msg)
    print("[WARN] " + msg)


def n(v):
    try:
        return float(v)
    except Exception:
        return 0.0


# 「每表 ≤ 4」只对【配置类】表成立；lesson/attendance/hour_ledger/log 是事实与流水，天然随运营增长
CONFIG_TABLES = ["teacher", "student", "course_type", "clazz", "clazz_student",
                 "student_course_hours", "holiday"]
FACT_TABLES = ["lesson", "attendance", "hour_ledger", "makeup_credit", "refund",
               "operation_log", "leave_request", "user"]

print("=" * 66)
print("〇、当前初始化账号与主数据")
print("=" * 66)
users = [r[0] for r in q("SELECT username FROM user ORDER BY id")]
teachers = [r[0] for r in q("SELECT name FROM teacher ORDER BY id")]
students = [r[0] for r in q("SELECT name FROM student ORDER BY id")]
print("  账号：", ", ".join(users))
print("  老师：", ", ".join(teachers))
print("  学员：", ", ".join(students))
check("初始化账号为 admin/chelizi/liang/jenny/wty",
      users == ["admin", "chelizi", "liang", "jenny", "wty"], users)
check("初始化老师为 车厘子/梁教练/Jenny",
      teachers == ["车厘子", "梁教练", "Jenny"], teachers)
check("初始化学员为 吴天宇", students == ["吴天宇"], students)

print()
print("=" * 66)
print("一、行数（配置类表 ≤ 4；事实/流水类表只做展示不设上限）")
print("=" * 66)
tables = q("SELECT table_name FROM information_schema.tables WHERE table_schema='course_mgmt' ORDER BY table_name")
rows = {}
print("  -- 配置类（列表页数据源，必须 ≤ 4）--")
over = []
for (t,) in tables:
    if t not in CONFIG_TABLES:
        continue
    cnt = int(q("SELECT COUNT(*) FROM `%s`" % t)[0][0])
    rows[t] = cnt
    flag = "OK " if cnt <= 4 else "超4"
    print("  %-20s %2d  %s" % (t, cnt, flag))
    if cnt > 4:
        over.append(t)
print("  -- 事实/流水类（会随运营增长）--")
for (t,) in tables:
    if t in CONFIG_TABLES:
        continue
    cnt = int(q("SELECT COUNT(*) FROM `%s`" % t)[0][0])
    rows[t] = cnt
    print("  %-20s %2d" % (t, cnt))
check("配置类表行数 ≤ 4", not over, over)

print()
print("=" * 66)
print("二、账要平：学员汇总 = 各课程包之和")
print("=" * 66)
bad = []
for sid, sname, th, rh, pt, pr in q(
        "SELECT s.id, s.name, s.total_hours, s.remain_hours, "
        "COALESCE(SUM(p.total_hours),0), COALESCE(SUM(p.remain_hours),0) "
        "FROM student s LEFT JOIN student_course_hours p ON p.student_id = s.id "
        "GROUP BY s.id, s.name, s.total_hours, s.remain_hours ORDER BY s.id"):
    ok = abs(n(th) - n(pt)) < 1e-6 and abs(n(rh) - n(pr)) < 1e-6
    print("  %-6s 汇总 total/remain = %s/%s，包之和 = %s/%s  %s"
          % (sname, th, rh, pt, pr, "✓" if ok else "✗"))
    if not ok:
        bad.append(sname)
check("学员汇总字段与课时包汇总一致", not bad, bad)

print()
print("=" * 66)
print("三、账要平：每个课程包 = 它的流水累加（含 balance_after 收口）")
print("  口径：total = 充值 + 退费（D34 三账同冲，退费会减 total），remain = 全类型流水之和")
print("=" * 66)
bad = []
for (pid, sname, cname, th, rh, ta, lh, ltop, lamt, lastbal) in q(
        "SELECT p.id, s.name, ct.name, p.total_hours, p.remain_hours, p.total_amount, "
        " (SELECT COALESCE(SUM(change_hours),0) FROM hour_ledger l WHERE l.student_id=p.student_id AND l.course_type_id=p.course_type_id),"
        " (SELECT COALESCE(SUM(change_hours),0) FROM hour_ledger l WHERE l.student_id=p.student_id AND l.course_type_id=p.course_type_id AND l.type IN ('TOP_UP','REFUND')),"
        " (SELECT COALESCE(SUM(amount),0) FROM hour_ledger l WHERE l.student_id=p.student_id AND l.course_type_id=p.course_type_id),"
        " (SELECT balance_after FROM hour_ledger l WHERE l.student_id=p.student_id AND l.course_type_id=p.course_type_id ORDER BY l.id DESC LIMIT 1) "
        "FROM student_course_hours p JOIN student s ON s.id=p.student_id JOIN course_type ct ON ct.id=p.course_type_id ORDER BY p.id"):
    ok = (abs(n(rh) - n(lh)) < 1e-6 and abs(n(th) - n(ltop)) < 1e-6
          and abs(n(ta) - n(lamt)) < 1e-6 and abs(n(rh) - n(lastbal)) < 1e-6)
    print("  %-6s/%-4s remain=%s 全流水和=%s | total=%s 充值减退费=%s | 金额=%s 流水金额=%s | 末笔余额=%s  %s"
          % (sname, cname, rh, lh, th, ltop, ta, lamt, lastbal, "✓" if ok else "✗"))
    if not ok:
        bad.append(sname + "/" + cname)
check("课时包余额/累计/金额/末笔余额 与流水完全对得上", not bad, bad)

print()
print("=" * 66)
print("四、课次快照：课程、老师、扣课时 是否与班级/课程一致")
print("=" * 66)
bad = []
for (lid, cname, lct, cct, ldh, ctdh, lt, ct_) in q(
        "SELECT l.id, c.name, l.course_type_id, c.course_type_id, l.deduct_hours, ct.deduct_hours, "
        " l.teacher_id, c.teacher_id "
        "FROM lesson l JOIN clazz c ON c.id=l.clazz_id JOIN course_type ct ON ct.id=l.course_type_id ORDER BY l.id"):
    ok = lct == cct and abs(n(ldh) - n(ctdh)) < 1e-6 and lt == ct_
    print("  课次#%s %-12s 扣课时=%s（课程默认=%s）老师=%s/班级老师=%s  %s"
          % (lid, cname, ldh, ctdh, lt, ct_, "✓" if ok else "✗"))
    if not ok:
        bad.append("lesson#" + lid)
check("课次课程/老师/扣课时快照一致", not bad, bad)

print()
print("=" * 66)
print("五、应到名单：按入班时间窗算出来的人，与考勤记录对照")
print("=" * 66)
bad = []
for (lid, ldate, cname, status, roster, marked) in q(
        "SELECT l.id, l.lesson_date, c.name, l.status,"
        " (SELECT COUNT(*) FROM clazz_student cs WHERE cs.clazz_id=l.clazz_id"
        "   AND cs.joined_at <= CONCAT(l.lesson_date,' ',l.start_time)"
        "   AND (cs.left_at IS NULL OR cs.left_at > CONCAT(l.lesson_date,' ',l.start_time))),"
        " (SELECT COUNT(*) FROM attendance a WHERE a.lesson_id=l.id) "
        "FROM lesson l JOIN clazz c ON c.id=l.clazz_id ORDER BY l.lesson_date, l.start_time"):
    print("  课次#%s %s %-12s %-9s 应到 %s 人，已点 %s 人" % (lid, ldate, cname, status, roster, marked))
    if status == "DONE" and roster != marked:
        bad.append("lesson#" + lid + " DONE 但未点全")
check("DONE 课次的应到名单全部有考勤", not bad, bad)

print()
print("=" * 66)
print("六、请假单：指向的课次/班级存在，学员在该班，该课次未真实点名")
print("  （请假审批通过会自动预标 LEAVE，属正常，不算「已点名」）")
print("=" * 66)
bad = []
for (lid, sname, cname, status, lstatus, ins, att) in q(
        "SELECT lr.id, s.name, c.name, lr.status, l.status,"
        " (SELECT COUNT(*) FROM clazz_student cs WHERE cs.clazz_id=lr.clazz_id AND cs.student_id=lr.student_id),"
        " (SELECT COUNT(*) FROM attendance a WHERE a.lesson_id=lr.lesson_id AND a.student_id=lr.student_id AND a.status IN ('PRESENT','ABSENT')) "
        "FROM leave_request lr JOIN student s ON s.id=lr.student_id JOIN clazz c ON c.id=lr.clazz_id "
        "LEFT JOIN lesson l ON l.id=lr.lesson_id ORDER BY lr.id"):
    ok = int(ins) > 0 and lstatus is not None and int(att) == 0
    print("  请假#%s %s %-12s 状态=%s / 课次状态=%s / 在该班=%s / 已真实点名=%s  %s"
          % (lid, sname, cname, status, lstatus, ins, att, "✓" if ok else "✗"))
    if not ok:
        bad.append("leave#" + lid)
check("请假单与课次/班级/考勤一致", not bad, bad)

print()
print("=" * 66)
print("七、引用完整性（没建外键，只能靠这里兜）")
print("=" * 66)
orphans = [
    ("课次→班级", "SELECT COUNT(*) FROM lesson l LEFT JOIN clazz c ON c.id=l.clazz_id WHERE c.id IS NULL"),
    ("课次→老师", "SELECT COUNT(*) FROM lesson l LEFT JOIN teacher t ON t.id=l.teacher_id WHERE t.id IS NULL"),
    ("课次→课程", "SELECT COUNT(*) FROM lesson l LEFT JOIN course_type ct ON ct.id=l.course_type_id WHERE ct.id IS NULL"),
    ("班级→课程", "SELECT COUNT(*) FROM clazz c LEFT JOIN course_type ct ON ct.id=c.course_type_id WHERE ct.id IS NULL"),
    ("班级→老师", "SELECT COUNT(*) FROM clazz c LEFT JOIN teacher t ON t.id=c.teacher_id WHERE t.id IS NULL"),
    ("入班→学员", "SELECT COUNT(*) FROM clazz_student cs LEFT JOIN student s ON s.id=cs.student_id WHERE s.id IS NULL"),
    ("考勤→课次", "SELECT COUNT(*) FROM attendance a LEFT JOIN lesson l ON l.id=a.lesson_id WHERE l.id IS NULL"),
    ("考勤→学员", "SELECT COUNT(*) FROM attendance a LEFT JOIN student s ON s.id=a.student_id WHERE s.id IS NULL"),
    ("流水→学员", "SELECT COUNT(*) FROM hour_ledger h LEFT JOIN student s ON s.id=h.student_id WHERE s.id IS NULL"),
    ("课时包→学员", "SELECT COUNT(*) FROM student_course_hours p LEFT JOIN student s ON s.id=p.student_id WHERE s.id IS NULL"),
    ("账号→老师", "SELECT COUNT(*) FROM user u LEFT JOIN teacher t ON t.id=u.teacher_id WHERE u.role='TEACHER' AND t.id IS NULL"),
    ("账号→学员", "SELECT COUNT(*) FROM user u LEFT JOIN student s ON s.id=u.student_id WHERE u.role='STUDENT' AND s.id IS NULL"),
]
bad = []
for name, sql in orphans:
    c = int(q(sql)[0][0])
    print("  %-10s 孤儿记录 %d 条" % (name, c))
    if c:
        bad.append(name)
check("没有孤儿引用", not bad, bad)

print()
print("=" * 66)
print("八、日期合理性")
print("=" * 66)
today = q("SELECT CURDATE()")[0][0]
print("  今天：", today)
bad = []
for (lid, ldate, status) in q("SELECT id, lesson_date, status FROM lesson ORDER BY lesson_date"):
    if ldate < today and status == "SCHEDULED":
        bad.append("课次#%s 已过期却还是 SCHEDULED" % lid)
    if ldate > today and status == "DONE":
        bad.append("课次#%s 未来却已 DONE" % lid)
check("过去课次不会停留在 SCHEDULED、未来课次不会提前 DONE", not bad, bad)

exp = q("SELECT COUNT(*) FROM student_course_hours WHERE expire_date < CURDATE()")[0][0]
check("没有一开卡就过期的课时包（过期 %s 个）" % exp, exp == "0", exp)
hol = q("SELECT COUNT(*) FROM holiday WHERE holiday_date < CURDATE()")[0][0]
warn("holiday 表里已过去的节假日 %s 条（无害，但可以清）" % hol) if hol != "0" else None

print()
print("=" * 66)
print("九、业务上“空着”的表（不违规，但演示时会看到空列表）")
print("=" * 66)
for t in ["makeup_credit", "refund", "operation_log"]:
    c = rows.get(t, 0)
    if c == 0:
        warn("%s = 0 条：界面对应列表会是空态" % t)

print()
print("=" * 66)
print("核验结果：%d 项通过，%d 项失败，%d 条提醒" % (len(PASS), len(FAIL), len(WARN)))
print("=" * 66)
if FAIL:
    for x in FAIL:
        print("  [FAIL] " + x)
    sys.exit(1)
