# -*- coding: utf-8 -*-
"""
课程管理系统 · 验收自测脚本（22 条）
用法：
  1) 先启动后端（course-mgmt/backend/run.bat），或直接跑「一键启动并自测.bat」
  2) python scripts/verify.py

脚本会：等待后端就绪 -> 逐条调用真实接口 -> 打印 PASS/FAIL -> 写 scripts/自测结果.md
注意：会创建若干「自测_<时间戳>」前缀的测试数据（上课类型/老师/学员/班级/课次），不影响演示数据。
"""
import json
import sys
import time
import datetime
import urllib.request
import urllib.error
import os

try:
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
except Exception:
    pass

BASE = os.environ.get("API_BASE", "http://127.0.0.1:8082/api/v1")
RESULTS = []
TS = datetime.datetime.now().strftime("%H%M%S")


def api(method, path, body=None, token=None, timeout=20):
    url = BASE + path
    data = None if body is None else json.dumps(body, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Content-Type", "application/json; charset=utf-8")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            raw = r.read().decode("utf-8")
            return r.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, {"message": raw}
    except Exception as e:
        return 0, {"message": "连接失败: %s" % e}


def check(name, ok, detail=""):
    RESULTS.append({"name": name, "ok": bool(ok), "detail": "" if ok else str(detail)[:300]})
    print(("[PASS] " if ok else "[FAIL] ") + name + ("" if ok else "   <- " + str(detail)[:200]))


def f(v):
    try:
        return round(float(v), 2)
    except Exception:
        return None


def login(u, p):
    st, b = api("POST", "/auth/login", {"username": u, "password": p})
    if st == 200 and b and b.get("token"):
        return b["token"], b
    return None, b


def wait_ready(max_sec=90):
    print("等待后端就绪 ...")
    for i in range(max_sec // 2):
        st, b = api("GET", "/auth/me", timeout=3)
        if st in (401, 200):
            print("后端已就绪（%.0fs）" % (i * 2))
            return True
        time.sleep(2)
    print("后端未就绪：请确认 run.bat 已在 8082 启动，且 MySQL 在 3306 运行")
    return False


def main():
    if not wait_ready():
        return 1

    # ---------- 0. 登录 ----------
    admin, admin_b = login("admin", "admin123")
    teacher1, t1_b = login("chelizi", "123456")
    student1, s1_b = login("wty", "123456")
    check("01 三角色种子账号均可登录", admin and teacher1 and student1,
          {"admin": bool(admin), "chelizi": bool(teacher1), "wty": bool(student1)})

    st, b = api("POST", "/auth/login", {"username": "admin", "password": "wrong"})
    check("02 错误密码返回 401", st == 401, (st, b))

    st, b = api("GET", "/course-types?offset=0&limit=10", token=teacher1)
    check("03 老师访问上课类型被 403 拦截（角色隔离）", st == 403, (st, b))

    # ---------- 1. 主数据 CRUD ----------
    st, ct = api("POST", "/course-types", {"name": "自测类型_" + TS, "deductHours": 0.5,
                                           "remark": "自测"}, token=admin)
    check("04a 管理员新增上课类型", st == 200 and ct and ct.get("id"), (st, ct))

    st, b = api("POST", "/course-types", {"name": "自测类型_" + TS, "deductHours": 1}, token=admin)
    check("04b 类型名重复返回 409", st == 409, (st, b))

    st, tc = api("POST", "/teachers", {"name": "自测老师_" + TS, "phone": "13700000000", "company": "自测机构"}, token=admin)
    check("05a 管理员新增老师", st == 200 and tc and tc.get("id"), (st, tc))

    st, acc = api("POST", "/teachers/%s/actions/create-account" % tc["id"],
                  {"username": "t_" + TS, "password": "abc123"}, token=admin)
    check("05b 给老师开账号", st == 200 and acc and acc.get("username"), (st, acc))

    t_new, _ = login("t_" + TS, "abc123")
    check("05c 新开账号可登录", bool(t_new))

    st, acc2 = api("POST", "/teachers/%s/actions/create-account" % tc["id"],
                   {"username": "t2_" + TS, "password": "abc123"}, token=admin)
    check("05d 重复开账号返回 409", st == 409, (st, acc2))

    st, stu = api("POST", "/students", {"name": "自测学员_" + TS, "phone": "13600000000"}, token=admin)
    check("06a 管理员新增学员", st == 200 and stu and stu.get("id"), (st, stu))

    st, acc3 = api("POST", "/students/%s/actions/create-account" % stu["id"],
                   {"username": "s_" + TS, "password": "abc123"}, token=admin)
    check("06b 给学员开账号", st == 200, (st, acc3))
    s_new_token, _ = login("s_" + TS, "abc123")
    check("06c 学员新账号可登录", bool(s_new_token))

    # ---------- 2. 充课时（按课程分账，D29）----------
    st, no_course = api("POST", "/students/%s/actions/top_up" % stu["id"],
                        {"hours": 10, "remark": "自测：未选课程"}, token=admin)
    check("07a 充课时不传 courseTypeId 返回 400",
          st == 400 and (no_course or {}).get("code") in ("COURSE_TYPE_REQUIRED", "VALIDATION_ERROR"),
          (st, no_course))

    st, s_after = api("POST", "/students/%s/actions/top_up" % stu["id"],
                      {"courseTypeId": ct["id"], "hours": 10, "remark": "自测充值"}, token=admin)
    check("07 充 10 课时（指定课程）：total 与 remain 同增", st == 200 and f(s_after.get("totalHours")) == 10.0
          and f(s_after.get("remainHours")) == 10.0, (st, s_after))

    # 第二门课程：验证“英语和数学是两个课时包”，互不影响
    st, ct2 = api("POST", "/course-types", {"name": "自测英语_" + TS, "deductHours": 2,
                                              "remark": "自测分账"}, token=admin)
    st, s_two = api("POST", "/students/%s/actions/top_up" % stu["id"],
                    {"courseTypeId": ct2["id"], "hours": 3, "remark": "自测充英语"}, token=admin)
    pk = {p["courseTypeId"]: f(p["remainHours"]) for p in ((s_two or {}).get("packages") or [])}
    check("07b 两门课程各一个课时包，余额独立",
          st == 200 and pk.get(ct["id"]) == 10.0 and pk.get(ct2["id"]) == 3.0
          and f((s_two or {}).get("remainHours")) == 13.0, (st, s_two))

    st, ch = api("GET", "/students/%s/course-hours" % stu["id"], token=admin)
    check("07c GET 学员课时包返回 2 个课程包且带课程名",
          st == 200 and len(ch or []) == 2 and all(p.get("courseTypeName") for p in ch), (st, ch))

    st, lst = api("GET", "/students?offset=0&limit=100", token=admin)
    row0 = next((x for x in ((lst or {}).get("data") or []) if x.get("id") == stu["id"]), {})
    check("07d 学员列表带紧凑摘要（课程名 + 余额）",
          st == 200 and "自测英语_" in str(row0.get("hoursSummary"))
          and str(row0.get("hoursSummary")).count("·") >= 1, (st, row0.get("hoursSummary")))

    # ---------- 2.b 单价与金额、按课时包一行（D31）----------
    st, mrow = api("POST", "/students", {"name": "自测金额_" + TS, "phone": "13600000001"}, token=admin)
    sid_m = mrow["id"]
    st1, m1 = api("POST", "/students/%s/actions/top_up" % sid_m,
                  {"courseTypeId": ct["id"], "hours": 10, "unitPrice": 100, "remark": "10 课时 @100"},
                  token=admin)
    p1 = {p["courseTypeId"]: p for p in (m1 or {}).get("packages", [])}.get(ct["id"], {})
    check("07e 充值带单价：累计金额 1000、均价 100",
          st1 == 200 and f(p1.get("totalAmount")) == 1000.0 and f(p1.get("avgPrice")) == 100.0, (st1, p1))

    st2, m2 = api("POST", "/students/%s/actions/top_up" % sid_m,
                  {"courseTypeId": ct["id"], "hours": 5, "unitPrice": 200, "remark": "涨价后 5 课时 @200"},
                  token=admin)
    p2 = {p["courseTypeId"]: p for p in (m2 or {}).get("packages", [])}.get(ct["id"], {})
    check("07f 涨价后加权均价 = 2000/15 = 133.33（旧课时不被涨价）",
          st2 == 200 and f(p2.get("totalAmount")) == 2000.0 and f(p2.get("avgPrice")) == 133.33, (st2, p2))
    check("07g 剩余折合金额 = 剩余课时 × 加权均价",
          f(p2.get("remainAmount")) == round(f(p2.get("remainHours")) * f(p2.get("avgPrice")), 2), p2)

    st, pr = api("GET", "/students/package-rows?offset=0&limit=100", token=admin)
    mine_m = [r for r in (pr or {}).get("data", []) if r["studentId"] == sid_m]
    check("07h 列表按课时包一行：含单价、累计充值课时、剩余折合金额",
          st == 200 and len(mine_m) == 1 and f(mine_m[0].get("avgPrice")) == 133.33
          and f(mine_m[0].get("remainAmount")) > 0, (st, mine_m))

    mine_stu = [r for r in (pr or {}).get("data", []) if r["studentId"] == stu["id"]]
    check("07i 双课程学员在列表里占两行（各带自己的课程与单价）",
          len(mine_stu) == 2 and len({r["courseTypeId"] for r in mine_stu}) == 2, mine_stu)

    st, no_pkg = api("POST", "/students", {"name": "自测无包_" + TS, "phone": "13600000002"}, token=admin)
    st, pr2 = api("GET", "/students/package-rows?offset=0&limit=200", token=admin)
    mine_n = [r for r in (pr2 or {}).get("data", []) if r["studentId"] == no_pkg["id"]]
    check("07j 没有课时包的学员仍占一行（hasPackage=false，不凭空消失）",
          len(mine_n) == 1 and mine_n[0].get("hasPackage") is False, mine_n)

    st, lg = api("GET", "/hour-ledgers?studentId=%s&type=TOP_UP" % stu["id"], token=admin)
    rows = (lg or {}).get("data") or []
    hit = [r for r in rows if r.get("courseTypeId") == ct["id"]]
    check("08 充课时产生 TOP_UP 流水（挂在对应课程上）",
          st == 200 and len(hit) == 1 and f(hit[0]["changeHours"]) == 10.0, (st, rows[:2]))

    # ---------- 3. 班级 + 入班 ----------
    st, cz = api("POST", "/classes", {"name": "自测班级_" + TS, "courseTypeId": ct["id"],
                                      "teacherId": tc["id"], "deductHours": None}, token=admin)
    check("09a 管理员新增班级", st == 200 and cz and cz.get("id"), (st, cz))

    st, join = api("POST", "/classes/%s/students" % cz["id"], {"studentId": stu["id"]}, token=admin)
    check("09b 学员入班", st == 200 and join and join.get("studentId") == stu["id"], (st, join))

    st, join2 = api("POST", "/classes/%s/students" % cz["id"], {"studentId": stu["id"]}, token=admin)
    check("09c 重复入班返回 409", st == 409, (st, join2))

    # ---------- 4. 批量排课 ----------
    tomorrow = datetime.date.today() + datetime.timedelta(days=1)
    weekdays = [tomorrow.isoweekday()]
    st, created = api("POST", "/lessons/actions/batch_create", {
        "clazzId": cz["id"], "fromDate": tomorrow.isoformat(),
        "toDate": (tomorrow + datetime.timedelta(days=8)).isoformat(),
        "weekdays": weekdays, "startTime": "10:00:00", "endTime": "11:00:00"
    }, token=admin)
    ok = st == 200 and isinstance(created, list) and len(created) >= 2
    check("10a 批量排课生成课次", ok, (st, created))
    snapshot_ok = ok and all(f(x["deductHours"]) == 0.5 for x in created)
    check("10b 课次 deduct_hours 为类型快照 0.5", snapshot_ok,
          [x.get("deductHours") for x in (created or [])])

    st, conflict = api("POST", "/lessons/actions/batch_create", {
        "clazzId": cz["id"], "fromDate": tomorrow.isoformat(),
        "toDate": (tomorrow + datetime.timedelta(days=8)).isoformat(),
        "weekdays": weekdays, "startTime": "10:00:00", "endTime": "11:00:00"
    }, token=admin)
    check("10c 老师时间冲突返回 400 TEACHER_TIME_CONFLICT",
          st == 400 and (conflict or {}).get("code") == "TEACHER_TIME_CONFLICT", (st, conflict))

    lesson_a = created[0]["id"] if ok else None
    lesson_b = created[1]["id"] if ok and len(created) > 1 else None

    st, roster = api("GET", "/lessons/%s/roster" % lesson_a, token=admin)
    check("11 应到名单包含该学员", st == 200 and any(r["studentId"] == stu["id"] for r in roster), (st, roster))

    # ---------- 5. 点名与课消 ----------
    st, res = api("POST", "/lessons/%s/attendance" % lesson_a,
                  {"items": [{"studentId": stu["id"], "status": "PRESENT"}]}, token=admin)
    remain1 = f((res or {}).get("results", [{}])[0].get("remainHoursAfter"))
    check("12a 点名 PRESENT 扣 0.5 课时", st == 200 and remain1 == 9.5, (st, res))

    st, lg = api("GET", "/hour-ledgers?studentId=%s&type=CONSUME" % stu["id"], token=admin)
    check("12b 产生 CONSUME 流水", st == 200 and len((lg or {}).get("data") or []) == 1, (st, lg))
    check("12c 流水带课程维度（courseTypeName）",
          st == 200 and ((lg or {}).get("data") or [{}])[0].get("courseTypeName") == ct["name"], (st, lg))

    st, two = api("GET", "/students/%s/course-hours" % stu["id"], token=admin)
    pk2 = {p["courseTypeId"]: f(p["remainHours"]) for p in (two or [])}
    check("12d 点名只扣课次所属课程，其他课程包余额不变",
          pk2.get(ct["id"]) == 9.5 and pk2.get(ct2["id"]) == 3.0, (pk2,))

    st, res2 = api("POST", "/lessons/%s/attendance" % lesson_a,
                   {"items": [{"studentId": stu["id"], "status": "PRESENT"}]}, token=admin)
    remain2 = f((res2 or {}).get("results", [{}])[0].get("remainHoursAfter"))
    check("13 重复提交 PRESENT 幂等（不重复扣）", st == 200 and remain2 == 9.5
          and (res2 or {}).get("results", [{}])[0].get("changed") is False, (st, res2))

    st, res3 = api("POST", "/lessons/%s/attendance" % lesson_a,
                   {"items": [{"studentId": stu["id"], "status": "ABSENT"}]}, token=admin)
    remain3 = f((res3 or {}).get("results", [{}])[0].get("remainHoursAfter"))
    check("14a PRESENT 改 ABSENT：课时加回", st == 200 and remain3 == 10.0, (st, res3))

    st, lg = api("GET", "/hour-ledgers?studentId=%s&type=REVERSAL" % stu["id"], token=admin)
    check("14b 冲正写 REVERSAL 流水", st == 200 and len((lg or {}).get("data") or []) == 1, (st, lg))

    # 再点回 PRESENT，供后续「已到课不得请假」用
    api("POST", "/lessons/%s/attendance" % lesson_a,
        {"items": [{"studentId": stu["id"], "status": "PRESENT"}]}, token=admin)

    # ---------- 6. 请假 ----------
    st, lv = api("POST", "/leave-requests", {"lessonId": lesson_a, "reason": "自测：已到课再请假"},
                 token=s_new_token)
    check("15a 已 PRESENT 的课次请假被拒 409",
          st == 409 and (lv or {}).get("code") == "LEAVE_CONFLICT_ATTENDED", (st, lv))

    st, lv2 = api("POST", "/leave-requests", {"lessonId": lesson_b, "reason": "自测：未点名请假"},
                  token=s_new_token)
    check("15b 未点名课次可提交请假", st == 200 and lv2 and lv2.get("status") == "PENDING", (st, lv2))

    st, lv3 = api("POST", "/leave-requests", {"lessonId": lesson_b, "reason": "自测：重复提交"},
                  token=s_new_token)
    check("15c 重复请假返回 409 LEAVE_DUPLICATED",
          st == 409 and (lv3 or {}).get("code") == "LEAVE_DUPLICATED", (st, lv3))

    st, before = api("GET", "/students/%s" % stu["id"], token=admin)
    st2, appr = api("POST", "/leave-requests/%s/actions/approve" % lv2["id"],
                    {"remark": "自测通过"}, token=t_new)
    check("16a 本班老师可通过请假", st2 == 200 and (appr or {}).get("status") == "APPROVED", (st2, appr))

    st, roster_b = api("GET", "/lessons/%s/roster" % lesson_b, token=admin)
    row = [r for r in (roster_b or []) if r["studentId"] == stu["id"]]
    check("16b 通过后考勤标记为 LEAVE", bool(row) and row[0].get("attendanceStatus") == "LEAVE", roster_b)

    st, after = api("GET", "/students/%s" % stu["id"], token=admin)
    check("16c 请假不扣课时（余额不变）",
          f(before.get("remainHours")) == f(after.get("remainHours")),
          (f(before.get("remainHours")), f(after.get("remainHours"))))

    # ---------- 7. 余额写保护 / 调账 ----------
    st, pr = api("PATCH", "/students/%s" % stu["id"], {"name": stu["name"], "remainHours": 999}, token=admin)
    check("17 PATCH 学员带 remainHours 返回 400 FIELD_NOT_ALLOWED",
          st == 400 and (pr or {}).get("code") == "FIELD_NOT_ALLOWED", (st, pr))

    st, st_before = api("GET", "/stats/students/%s" % stu["id"], token=admin)
    net_before = f(st_before.get("netConsume"))
    total_before = f(st_before.get("totalHours"))
    remain_before = f(st_before.get("remainHours"))

    st, adj = api("POST", "/students/%s/actions/adjust_hours" % stu["id"],
                  {"courseTypeId": ct["id"], "hours": -5, "remark": "自测调减"}, token=admin)
    check("18a 调账 -5：余额减 5、total 不变",
          st == 200 and f(adj.get("remainHours")) == round(remain_before - 5, 2)
          and f(adj.get("totalHours")) == total_before, (st, adj, remain_before, total_before))

    st, st_after = api("GET", "/stats/students/%s" % stu["id"], token=admin)
    check("18b 调账不影响净消耗", f(st_after.get("netConsume")) == net_before,
          (net_before, st_after.get("netConsume")))

    # ---------- 8. 取消课次 ----------
    remain_pre = f((api("GET", "/students/%s" % stu["id"], token=admin)[1]).get("remainHours"))
    st, cx = api("PATCH", "/lessons/%s" % lesson_a, {"status": "CANCELLED"}, token=admin)
    check("19a 取消已点名课次成功", st == 200 and (cx or {}).get("status") == "CANCELLED", (st, cx))

    remain_post = f((api("GET", "/students/%s" % stu["id"], token=admin)[1]).get("remainHours"))
    check("19b 取消时自动冲正（余额加回）", round(remain_post - remain_pre, 2) == 0.5,
          (remain_pre, remain_post))

    st, cnt = api("POST", "/lessons/%s/attendance" % lesson_a,
                  {"items": [{"studentId": stu["id"], "status": "PRESENT"}]}, token=admin)
    check("19c 已取消课次拒绝点名 409",
          st == 409 and (cnt or {}).get("code") == "LESSON_CANCELLED", (st, cnt))

    # ---------- 9. 统计 ----------
    st, ov = api("GET", "/stats/overview", token=admin)
    check("20 管理员看板返回关键指标",
          st == 200 and all(k in ov for k in ("todayLessons", "pendingLeaves", "lowHoursCount",
                                              "classAttendRate", "netConsumeTotal")), (st, ov))

    st, stu_stat = api("GET", "/stats/students/%s" % stu["id"], token=admin)
    check("21 个人统计口径正确（已取消课次不计入到课）",
          st == 200 and (stu_stat or {}).get("presentCount") == 0
          and (stu_stat or {}).get("leaveCount") == 1, (st, stu_stat))

    st, deny = api("GET", "/stats/students/%s" % stu["id"], token=login("wty", "123456")[0])
    check("22a 他人无权查看该学员统计 403", st == 403, (st, deny))

    # ---------- 10. 操作日志（改判） ----------
    st, over = api("POST", "/leave-requests/%s/actions/reject" % lv2["id"],
                   {"remark": "自测：管理员改判驳回"}, token=admin)
    check("22b 管理员可改判已通过请假", st == 200 and (over or {}).get("status") == "REJECTED", (st, over))

    st, logs = api("GET", "/operation-logs?targetType=LEAVE_REQUEST&targetId=%s" % lv2["id"], token=admin)
    has_override = any(x.get("action") == "LEAVE_OVERRIDE" for x in (logs or []))
    check("22c 改判写入 operation_log 且可查询", st == 200 and has_override, (st, logs))

    st, logs2 = api("GET", "/operation-logs?targetType=LESSON&targetId=%s" % lesson_a, token=admin)
    check("22d 取消课次写入 operation_log",
          st == 200 and any(x.get("action") == "CANCEL_LESSON" for x in (logs2 or [])), (st, logs2))

    # ---------- 11. 本期负向验收 ----------
    remain_after_cancel = f((api("GET", "/students/%s" % stu["id"], token=admin)[1]).get("remainHours"))
    st, cx2 = api("PATCH", "/lessons/%s" % lesson_a, {"status": "CANCELLED"}, token=admin)
    remain_after_cancel2 = f((api("GET", "/students/%s" % stu["id"], token=admin)[1]).get("remainHours"))
    check("23 同一课次第二次取消必须失败且余额不再变化",
          st == 409 and remain_after_cancel2 == remain_after_cancel, (st, cx2, remain_after_cancel, remain_after_cancel2))

    stu1_token, _ = login("wty", "123456")
    st, deny_roster = api("GET", "/lessons/%s/roster" % lesson_b, token=stu1_token)
    check("24 学员读取他人课次名单必须 403", st == 403, (st, deny_roster))

    st, deny_clazz = api("GET", "/classes/%s/students" % cz["id"], token=stu1_token)
    check("25 学员读取他人班级名单必须 403", st == 403, (st, deny_clazz))

    st, deny_leave = api("POST", "/leave-requests",
                         {"lessonId": lesson_b, "reason": "自测：不在名单请假"}, token=stu1_token)
    check("26 学员对不在名单的课次请假必须失败",
          st in (400, 403, 409) and (deny_leave or {}).get("code") in
          ("NOT_IN_ROSTER", "LEAVE_CONFLICT_ATTENDED", "LEAVE_DUPLICATED", "LESSON_CANCELLED"),
          (st, deny_leave))

    st, deny_mark_leave = api("POST", "/lessons/%s/attendance" % lesson_b,
                              {"items": [{"studentId": stu["id"], "status": "LEAVE"}]}, token=admin)
    check("27 点名直接提交请假必须失败",
          st == 400 and (deny_mark_leave or {}).get("code") == "ATTENDANCE_INVALID", (st, deny_mark_leave))

    st, deny_range = api("POST", "/leave-requests",
                         {"startDate": tomorrow.isoformat(),
                          "endDate": (tomorrow + datetime.timedelta(days=7)).isoformat(),
                          "reason": "自测：范围请假不选班"}, token=s_new_token)
    check("28 范围请假不选班级必须失败",
          st == 400 and (deny_range or {}).get("code") == "CLAZZ_REQUIRED", (st, deny_range))

    # ---------- 汇总 ----------
    passed = sum(1 for r in RESULTS if r["ok"])
    total = len(RESULTS)
    print("\n" + "=" * 60)
    print("自测结果：%d/%d 通过" % (passed, total))
    print("=" * 60)
    for r in RESULTS:
        print(("  [OK] " if r["ok"] else "  [X ] ") + r["name"] + ("" if r["ok"] else "  <- " + r["detail"]))

    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "自测结果.md")
    with open(out, "w", encoding="utf-8") as fp:
        fp.write("# 验收自测结果\n\n")
        fp.write("- 时间：%s\n" % datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S"))
        fp.write("- 通过率：**%d/%d**\n\n" % (passed, total))
        fp.write("| # | 用例 | 结果 | 备注 |\n|---|---|---|---|\n")
        for i, r in enumerate(RESULTS, 1):
            fp.write("| %d | %s | %s | %s |\n" % (i, r["name"], "✅ PASS" if r["ok"] else "❌ FAIL",
                                                  r["detail"].replace("|", "\\|")))
    print("\n明细已写入：%s" % out)
    return 0 if passed == total else 2


if __name__ == "__main__":
    sys.exit(main())
