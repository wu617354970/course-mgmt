# -*- coding: utf-8 -*-
"""
D32-D34 专项自测：课时包有效期 / 补课凭证 / 退费
跑法（在 course-mgmt 目录）：py scripts\\verify-d32-d34.py
前置：MySQL 3306 已起、后端 8082 已起
说明：造的数据一律带 E2E 前缀，可用 sql\\cleanup-e2e.sql 清理。
"""
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import date, timedelta

BASE = os.environ.get("API_BASE", "http://127.0.0.1:8082/api/v1")
MYSQL = r"H:\mysql8.4\bin\mysql.exe"
# 密码与 application.yml 默认 DB_PASSWORD=course123 一致（勿用带 @ 的旧口令，CLI 易解析失败）
DB = ["-h127.0.0.1", "-P3306", "-ucourse", "-pcourse123",
      "--default-character-set=utf8mb4", "course_mgmt", "-N", "-B"]

TS = time.strftime("%H%M%S")
PASS, FAIL = [], []


def api(method, path, body=None, token=None):
    data = json.dumps(body).encode("utf-8") if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=25) as r:
            raw = r.read().decode("utf-8")
            return r.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, raw


def sql(q):
    r = subprocess.run([MYSQL] + DB + ["-e", q], capture_output=True, text=True,
                       encoding="utf-8", errors="replace")
    return (r.stdout or "").strip()


def check(name, ok, detail=""):
    (PASS if ok else FAIL).append(name)
    mark = "[PASS] " if ok else "[FAIL] "
    print(mark + name + ("" if ok else "   <- " + str(detail)[:400]))


def f(v, d=0.0):
    try:
        return float(v)
    except Exception:
        return d


def pkg_of(student_id, ct_id, token):
    st, list_ = api("GET", "/students/%s/course-hours" % student_id, token=token)
    for p in (list_ or []):
        if p.get("courseTypeId") == ct_id:
            return p
    return {}


def make_lesson(clazz_id, teacher_id, day, token):
    """在指定日期找一个不冲突的小时档排一节课，返回课次 id"""
    wd = day.isoweekday()
    for h in range(8, 22):
        st, res = api("POST", "/lessons/actions/batch_create", {
            "clazzId": clazz_id,
            "teacherId": teacher_id,
            "fromDate": str(day),
            "toDate": str(day),
            "weekdays": [0, 1, 2, 3, 4, 5, 6, 7],
            "startTime": "%02d:00:00" % h,
            "endTime": "%02d:00:00" % (h + 1),
        }, token=token)
        if st == 200 and res:
            return res[0]["id"]
        if st not in (400, 409):
            raise RuntimeError("排课失败 %s %s" % (st, res))
    raise RuntimeError("排课找不到空档（%s 教师#%s）" % (day, teacher_id))


def setup():
    st, body = api("POST", "/auth/login", {"username": "admin", "password": "admin123"})
    if st != 200:
        print("管理员登录失败", st, body)
        sys.exit(1)
    admin = body["token"]

    st, teachers = api("GET", "/teachers?offset=0&limit=1", token=admin)
    teacher = (teachers.get("data") or teachers)[0] if isinstance(teachers, dict) else teachers[0]

    ct_name = "E2E有效期_" + TS
    st, ct = api("POST", "/course-types",
                 {"name": ct_name, "deductHours": 1, "unitPrice": 100, "remark": "D32-D34 自测"}, token=admin)
    if st != 200:
        print("建课程失败", st, ct)
        sys.exit(1)
    return admin, teacher, ct


def new_student(admin, name):
    st, s = api("POST", "/students", {"name": name, "phone": "13900000000"}, token=admin)
    return s


def new_clazz(admin, name, ct, teacher):
    st, c = api("POST", "/classes",
                {"name": name, "courseTypeId": ct["id"], "teacherId": teacher["id"], "deductHours": 1},
                token=admin)
    return c


def main():
    admin, teacher, ct = setup()
    today = date.today()
    print("=" * 60)
    print("D32 课时包有效期")
    print("=" * 60)

    # ---------- A. 有效期 ----------
    a = new_student(admin, "E2E有效期_" + TS)
    st, sv = api("POST", "/students/%s/actions/top_up" % a["id"],
                 {"courseTypeId": ct["id"], "hours": 2, "unitPrice": 100, "validMonths": 12}, token=admin)
    p = {x["courseTypeId"]: x for x in (sv or {}).get("packages", [])}.get(ct["id"], {})
    expect = str(today.replace(year=today.year + 1))
    check("A1 充值 validMonths=12 → 到期日 = 今天+12 个月（%s）" % expect,
          st == 200 and p.get("expireDate") == expect and f(p.get("remainHours")) == 2,
          (st, p.get("expireDate"), p.get("remainHours")))
    check("A2 未过期：expired=false、daysToExpire≈365、可用课时=剩余",
          p.get("expired") is False and (p.get("daysToExpire") or 0) > 300
          and f(p.get("availableHours")) == 2, p)

    st, sv2 = api("POST", "/students/%s/actions/top_up" % a["id"],
                  {"courseTypeId": ct["id"], "hours": 1, "unitPrice": 100, "validMonths": 0}, token=admin)
    p2 = {x["courseTypeId"]: x for x in (sv2 or {}).get("packages", [])}.get(ct["id"], {})
    check("A3 再充 validMonths=0 → 该包变永久有效（expireDate=null）",
          st == 200 and p2.get("expireDate") is None and f(p2.get("remainHours")) == 3,
          (st, p2.get("expireDate"), p2.get("remainHours")))

    # 造过期：直接改库（没有「改有效期」的对外接口，这是刻意的——有效期只能由充值决定）
    sql("UPDATE student_course_hours SET expire_date = DATE_SUB(CURDATE(), INTERVAL 1 DAY) "
        "WHERE student_id = %s AND course_type_id = %s" % (a["id"], ct["id"]))
    p3 = pkg_of(a["id"], ct["id"], admin)
    check("A4 过期后：expired=true、可用课时归零、剩余课时仍保留（可退费）",
          p3.get("expired") is True and f(p3.get("availableHours")) == 0
          and f(p3.get("remainHours")) == 3, p3)

    clazz_a = new_clazz(admin, "E2E有效班_" + TS, ct, teacher)
    api("POST", "/classes/%s/students" % clazz_a["id"], {"studentId": a["id"]}, token=admin)
    lesson_a = make_lesson(clazz_a["id"], teacher["id"], today + timedelta(days=40), admin)
    st, res_a = api("POST", "/lessons/%s/attendance" % lesson_a,
                    {"items": [{"studentId": a["id"], "status": "PRESENT"}]}, token=admin)
    check("A5 过期课时包点名 → 409 PACKAGE_EXPIRED（不会把余额越扣越乱）",
          st == 409 and (res_a or {}).get("code") == "PACKAGE_EXPIRED", (st, res_a))

    sql("UPDATE student_course_hours SET expire_date = DATE_ADD(CURDATE(), INTERVAL 12 MONTH) "
        "WHERE student_id = %s AND course_type_id = %s" % (a["id"], ct["id"]))
    st, res_a2 = api("POST", "/lessons/%s/attendance" % lesson_a,
                     {"items": [{"studentId": a["id"], "status": "PRESENT"}]}, token=admin)
    after = pkg_of(a["id"], ct["id"], admin)
    check("A6 续费激活后同名课次可正常点名，余额 3-1=2",
          st == 200 and f(after.get("remainHours")) == 2, (st, after.get("remainHours")))

    print()
    print("=" * 60)
    print("D33 补课凭证：请假落下的课不会凭空消失")
    print("=" * 60)

    b = new_student(admin, "E2E补课_" + TS)
    api("POST", "/students/%s/actions/top_up" % b["id"],
        {"courseTypeId": ct["id"], "hours": 4, "unitPrice": 100}, token=admin)
    uname = "e2e_b_%s" % TS
    api("POST", "/students/%s/actions/create-account" % b["id"],
        {"username": uname, "password": "stu123456"}, token=admin)
    st, sb = api("POST", "/auth/login", {"username": uname, "password": "stu123456"})
    stu_token = (sb or {}).get("token")

    clazz_b = new_clazz(admin, "E2E补课班_" + TS, ct, teacher)
    api("POST", "/classes/%s/students" % clazz_b["id"], {"studentId": b["id"]}, token=admin)
    lesson_b = make_lesson(clazz_b["id"], teacher["id"], today + timedelta(days=41), admin)

    st, lv = api("POST", "/leave-requests", {"lessonId": lesson_b, "reason": "自测：请假看凭证"}, token=stu_token)
    leave_id = (lv or {}).get("id")
    st, ap = api("POST", "/leave-requests/%s/actions/approve" % leave_id, {"remark": "同意"}, token=admin)
    before_b = pkg_of(b["id"], ct["id"], admin)
    check("B1 请假通过后余额不变（请假不扣课时）",
          st == 200 and f(before_b.get("remainHours")) == 4, (st, before_b.get("remainHours")))

    st, credits = api("GET", "/students/%s/makeup-credits?status=OPEN" % b["id"], token=admin)
    c0 = (credits or [{}])[0]
    check("B2 自动生成 1 张待补课时凭证（OPEN，1 课时，挂在该课程上）",
          st == 200 and len(credits or []) == 1 and c0.get("status") == "OPEN"
          and f(c0.get("hours")) == 1 and c0.get("courseTypeId") == ct["id"], (st, credits))

    # 补课：手工登记 + 用凭证核销
    st, mc = api("POST", "/students/%s/actions/manual-consume" % b["id"], {
        "clazzId": clazz_b["id"],
        "lessonDate": str(today + timedelta(days=42)),
        "startTime": "20:00:00",
        "endTime": "21:00:00",
        "makeupCreditId": c0.get("id"),
        "remark": "用待补课时补课",
    }, token=admin)
    after_b = pkg_of(b["id"], ct["id"], admin)
    check("B3 用凭证补课：余额仍 4（不额外扣课时），返回 deductHours=0",
          st == 200 and f(after_b.get("remainHours")) == 4 and f((mc or {}).get("deductHours")) == 0,
          (st, mc, after_b.get("remainHours")))

    st, credits2 = api("GET", "/students/%s/makeup-credits" % b["id"], token=admin)
    used = [x for x in (credits2 or []) if x.get("id") == c0.get("id")]
    check("B4 凭证状态变为 USED，并记录用在哪个课次",
          bool(used) and used[0].get("status") == "USED" and used[0].get("usedLessonId"), used)

    st, dup = api("POST", "/students/%s/actions/manual-consume" % b["id"], {
        "clazzId": clazz_b["id"],
        "lessonDate": str(today + timedelta(days=43)),
        "startTime": "20:00:00",
        "endTime": "21:00:00",
        "makeupCreditId": c0.get("id"),
    }, token=admin)
    check("B5 同一张凭证不能重复核销 → 409 MAKEUP_NOT_OPEN",
          st == 409 and (dup or {}).get("code") == "MAKEUP_NOT_OPEN", (st, dup))

    # 请假被驳回 → 凭证作废
    lesson_b2 = make_lesson(clazz_b["id"], teacher["id"], today + timedelta(days=44), admin)
    st, lv2 = api("POST", "/leave-requests", {"lessonId": lesson_b2, "reason": "自测：驳回看凭证"}, token=stu_token)
    api("POST", "/leave-requests/%s/actions/approve" % lv2["id"], {"remark": "先同意"}, token=admin)
    st, c3 = api("GET", "/students/%s/makeup-credits?status=OPEN" % b["id"], token=admin)
    has_open = len(c3 or [])
    api("POST", "/leave-requests/%s/actions/reject" % lv2["id"], {"remark": "改判驳回"}, token=admin)
    st, c4 = api("GET", "/students/%s/makeup-credits?status=OPEN" % b["id"], token=admin)
    check("B6 请假被改判驳回 → 对应凭证自动作废（OPEN 从 %d 张变 0 张）" % has_open,
          has_open == 1 and len(c4 or []) == 0, (has_open, c4))

    # 凭证课时必须等于本次补课应扣课时
    lesson_b3 = make_lesson(clazz_b["id"], teacher["id"], today + timedelta(days=45), admin)
    st, lv3 = api("POST", "/leave-requests", {"lessonId": lesson_b3, "reason": "自测：课时不等"}, token=stu_token)
    api("POST", "/leave-requests/%s/actions/approve" % lv3["id"], {"remark": "同意"}, token=admin)
    st, open3 = api("GET", "/students/%s/makeup-credits?status=OPEN" % b["id"], token=admin)
    c_mis = (open3 or [{}])[0]
    st, mis = api("POST", "/students/%s/actions/manual-consume" % b["id"], {
        "clazzId": clazz_b["id"],
        "lessonDate": str(today + timedelta(days=46)),
        "startTime": "19:00:00",
        "endTime": "21:00:00",
        "deductHours": 2,
        "makeupCreditId": c_mis.get("id"),
        "remark": "课时不等应拒绝",
    }, token=admin)
    check("B7 凭证课时不等于补课课时必须失败",
          st == 400 and (mis or {}).get("code") == "MAKEUP_HOURS_MISMATCH", (st, mis, c_mis))

    # 课包过期后，凭证补课同样拒绝
    sql("UPDATE student_course_hours SET expire_date = DATE_SUB(CURDATE(), INTERVAL 1 DAY) "
        "WHERE student_id = %s AND course_type_id = %s" % (b["id"], ct["id"]))
    st, exp_mc = api("POST", "/students/%s/actions/manual-consume" % b["id"], {
        "clazzId": clazz_b["id"],
        "lessonDate": str(today + timedelta(days=47)),
        "startTime": "19:00:00",
        "endTime": "20:00:00",
        "makeupCreditId": c_mis.get("id"),
        "remark": "过期课包不能补课",
    }, token=admin)
    check("B8 课包过期后用凭证补课必须失败",
          st == 409 and (exp_mc or {}).get("code") == "PACKAGE_EXPIRED", (st, exp_mc))
    sql("UPDATE student_course_hours SET expire_date = DATE_ADD(CURDATE(), INTERVAL 12 MONTH) "
        "WHERE student_id = %s AND course_type_id = %s" % (b["id"], ct["id"]))

    # 取消用凭证上的补课课次：余额不变，凭证恢复未使用
    remain_before_makeup = f(pkg_of(b["id"], ct["id"], admin).get("remainHours"))
    st, mc2 = api("POST", "/students/%s/actions/manual-consume" % b["id"], {
        "clazzId": clazz_b["id"],
        "lessonDate": str(today + timedelta(days=48)),
        "startTime": "19:00:00",
        "endTime": "20:00:00",
        "makeupCreditId": c_mis.get("id"),
        "remark": "再次核销后取消",
    }, token=admin)
    makeup_lesson_id = (mc2 or {}).get("lessonId")
    st, cx_mk = api("PATCH", "/lessons/%s" % makeup_lesson_id, {"status": "CANCELLED"}, token=admin)
    remain_after_cancel_mk = f(pkg_of(b["id"], ct["id"], admin).get("remainHours"))
    st, cred_reopen = api("GET", "/students/%s/makeup-credits" % b["id"], token=admin)
    reopened = [x for x in (cred_reopen or []) if x.get("id") == c_mis.get("id")]
    check("B9 取消补课课次后余额不变，凭证恢复未使用",
          st == 200 and (cx_mk or {}).get("status") == "CANCELLED"
          and remain_after_cancel_mk == remain_before_makeup
          and bool(reopened) and reopened[0].get("status") == "OPEN",
          (st, cx_mk, remain_before_makeup, remain_after_cancel_mk, reopened))

    # 请假改到课后，未使用凭证作废
    lesson_b4 = make_lesson(clazz_b["id"], teacher["id"], today + timedelta(days=49), admin)
    st, lv4 = api("POST", "/leave-requests", {"lessonId": lesson_b4, "reason": "自测：改到课作废凭证"}, token=stu_token)
    api("POST", "/leave-requests/%s/actions/approve" % lv4["id"], {"remark": "同意"}, token=admin)
    st, open4 = api("GET", "/students/%s/makeup-credits?status=OPEN" % b["id"], token=admin)
    src4 = [x for x in (open4 or []) if x.get("sourceLessonId") == lesson_b4]
    st, to_present = api("POST", "/lessons/%s/attendance" % lesson_b4,
                         {"items": [{"studentId": b["id"], "status": "PRESENT"}]}, token=admin)
    st, after_present = api("GET", "/students/%s/makeup-credits" % b["id"], token=admin)
    voided = [x for x in (after_present or []) if src4 and x.get("id") == src4[0].get("id")]
    check("B10 请假改到课后，未使用凭证变为作废",
          st == 200 and bool(src4) and bool(voided) and voided[0].get("status") == "VOID",
          (st, to_present, src4, voided))

    # 手工课消只影响被登记学员
    mate = new_student(admin, "E2E同伴_" + TS)
    api("POST", "/students/%s/actions/top_up" % mate["id"],
        {"courseTypeId": ct["id"], "hours": 2, "unitPrice": 100}, token=admin)
    api("POST", "/classes/%s/students" % clazz_b["id"], {"studentId": mate["id"]}, token=admin)
    st, personal = api("POST", "/students/%s/actions/manual-consume" % b["id"], {
        "clazzId": clazz_b["id"],
        "lessonDate": str(today + timedelta(days=50)),
        "startTime": "18:00:00",
        "endTime": "19:00:00",
        "remark": "个人补录不应进同学课表",
    }, token=admin)
    personal_lesson = (personal or {}).get("lessonId")
    st, mate_lessons = api("GET", "/lessons?studentId=%s&offset=0&limit=200" % mate["id"], token=admin)
    mate_ids = [x.get("id") for x in ((mate_lessons or {}).get("data") or [])]
    check("B11 给一名学员手工课消后，同班其他学员课表不新增这节课",
          st == 200 and personal_lesson and personal_lesson not in mate_ids,
          (st, personal, mate_ids[:20], personal_lesson))

    print()
    print("=" * 60)
    print("D34 退费：申请不动账，审批才冲账")
    print("=" * 60)

    d = new_student(admin, "E2E退费_" + TS)
    st, dv = api("POST", "/students/%s/actions/top_up" % d["id"],
                 {"courseTypeId": ct["id"], "hours": 4, "unitPrice": 100, "remark": "4 课时 @100"}, token=admin)
    pd = {x["courseTypeId"]: x for x in (dv or {}).get("packages", [])}.get(ct["id"], {})
    check("C1 前置：充 4 课时 @100，累计金额 400、均价 100",
          st == 200 and f(pd.get("totalAmount")) == 400 and f(pd.get("avgPrice")) == 100, pd)

    st, stats_before = api("GET", "/stats/students/%s" % d["id"], token=admin)
    net_before = f((stats_before or {}).get("netConsumeHours"))

    st, r1 = api("POST", "/students/%s/actions/refund" % d["id"],
                 {"courseTypeId": ct["id"], "hours": 2, "reason": "自测退费"}, token=admin)
    check("C2 申请退 2 课时：单价取加权均价 100、金额 200、状态 PENDING",
          st == 200 and f((r1 or {}).get("unitPrice")) == 100 and f((r1 or {}).get("amount")) == 200
          and (r1 or {}).get("status") == "PENDING", (st, r1))

    p_still = pkg_of(d["id"], ct["id"], admin)
    check("C3 申请阶段不动账：余额仍 4、累计金额仍 400",
          f(p_still.get("remainHours")) == 4 and f(p_still.get("totalAmount")) == 400, p_still)

    st, r_bad = api("POST", "/refunds/%s/actions/approve" % r1["id"],
                    {"confirmPassword": "wrong-pwd"}, token=admin)
    check("C4 审批密码错误 → 403 INVALID_PASSWORD，且不记账",
          st == 403 and (r_bad or {}).get("code") == "INVALID_PASSWORD", (st, r_bad))

    p_mid = pkg_of(d["id"], ct["id"], admin)
    check("C5 密码错后余额仍 4（失败的审批没有副作用）", f(p_mid.get("remainHours")) == 4, p_mid)

    st, r2 = api("POST", "/refunds/%s/actions/approve" % r1["id"],
                 {"confirmPassword": "admin123", "remark": "同意退款"}, token=admin)
    p_after = pkg_of(d["id"], ct["id"], admin)
    check("C6 审批通过：余额 4→2、累计课时 4→2、累计金额 400→200（三账同冲，均价不变）",
          st == 200 and (r2 or {}).get("status") == "APPROVED"
          and f(p_after.get("remainHours")) == 2 and f(p_after.get("totalHours")) == 2
          and f(p_after.get("totalAmount")) == 200 and f(p_after.get("avgPrice")) == 100,
          (st, r2 and r2.get("status"), p_after))

    st, st_after = api("GET", "/stats/students/%s" % d["id"], token=admin)
    net_after = f((st_after or {}).get("netConsumeHours"))
    check("C7 退费不计入净消耗（%s → %s）" % (net_before, net_after), net_before == net_after,
          (stats_before, st_after))

    st, led = api("GET", "/hour-ledgers?studentId=%s&offset=0&limit=50" % d["id"], token=admin)
    rows = (led or {}).get("data") or []
    refund_rows = [x for x in rows if x.get("type") == "REFUND"]
    check("C8 生成 REFUND 流水：-2 课时 / -200 元 / 单价 100",
          len(refund_rows) == 1 and f(refund_rows[0].get("changeHours")) == -2
          and f(refund_rows[0].get("amount")) == -200
          and f(refund_rows[0].get("unitPrice")) == 100, refund_rows)

    st, r3 = api("POST", "/students/%s/actions/refund" % d["id"],
                 {"courseTypeId": ct["id"], "hours": 5, "reason": "超额退费"}, token=admin)
    check("C9 申请退 5 课时（剩余 2）→ 409 REFUND_EXCEED_REMAIN",
          st == 409 and (r3 or {}).get("code") == "REFUND_EXCEED_REMAIN", (st, r3))

    st, pend = api("GET", "/refunds?status=PENDING&offset=0&limit=50", token=admin)
    mine = [x for x in ((pend or {}).get("data") or []) if x.get("studentId") == d["id"]]
    check("C10 待审批列表里查不到已处理的单子（该学员 PENDING=0）", st == 200 and len(mine) == 0, mine)

    st, r4 = api("POST", "/students/%s/actions/refund" % d["id"],
                 {"courseTypeId": ct["id"], "hours": 1, "reason": "驳回测试"}, token=admin)
    st, r5 = api("POST", "/refunds/%s/actions/reject" % r4["id"], {"remark": "不批"}, token=admin)
    p_final = pkg_of(d["id"], ct["id"], admin)
    check("C11 驳回退费单：状态 REJECTED 且余额不变（仍 2）",
          st == 200 and (r5 or {}).get("status") == "REJECTED" and f(p_final.get("remainHours")) == 2,
          (st, r5 and r5.get("status"), p_final.get("remainHours")))

    # 退费通过后作废该课程未使用凭证
    e = new_student(admin, "E2E退费凭证_" + TS)
    api("POST", "/students/%s/actions/top_up" % e["id"],
        {"courseTypeId": ct["id"], "hours": 4, "unitPrice": 100}, token=admin)
    uname_e = "e2e_e_%s" % TS
    api("POST", "/students/%s/actions/create-account" % e["id"],
        {"username": uname_e, "password": "stu123456"}, token=admin)
    st, se = api("POST", "/auth/login", {"username": uname_e, "password": "stu123456"})
    e_token = (se or {}).get("token")
    clazz_e = new_clazz(admin, "E2E退费凭证班_" + TS, ct, teacher)
    api("POST", "/classes/%s/students" % clazz_e["id"], {"studentId": e["id"]}, token=admin)
    lesson_e = make_lesson(clazz_e["id"], teacher["id"], today + timedelta(days=51), admin)
    st, lv_e = api("POST", "/leave-requests", {"lessonId": lesson_e, "reason": "自测：退费作废凭证"}, token=e_token)
    api("POST", "/leave-requests/%s/actions/approve" % lv_e["id"], {"remark": "同意"}, token=admin)
    st, open_e = api("GET", "/students/%s/makeup-credits?status=OPEN" % e["id"], token=admin)
    st, rf_e = api("POST", "/students/%s/actions/refund" % e["id"],
                   {"courseTypeId": ct["id"], "hours": 1, "reason": "退费作废凭证"}, token=admin)
    st, rf_ok = api("POST", "/refunds/%s/actions/approve" % rf_e["id"],
                    {"confirmPassword": "admin123", "remark": "同意退款"}, token=admin)
    st, after_e = api("GET", "/students/%s/makeup-credits?status=OPEN" % e["id"], token=admin)
    check("C12 退费通过后，该课程未使用凭证全部作废",
          st == 200 and len(open_e or []) == 1 and (rf_ok or {}).get("status") == "APPROVED"
          and len(after_e or []) == 0, (open_e, rf_ok, after_e))

    print()
    print("=" * 60)
    print("自测结果：%d/%d 通过" % (len(PASS), len(PASS) + len(FAIL)))
    print("=" * 60)
    if FAIL:
        for x in FAIL:
            print("  [FAIL] " + x)
        sys.exit(1)


if __name__ == "__main__":
    main()
