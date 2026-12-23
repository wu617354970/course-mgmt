# -*- coding: utf-8 -*-
"""
排课删除 + 点名后补请假 专项自测。
用法：后端已在 8082 启动后执行 python scripts/verify-delete-leave.py
"""
import datetime
import json
import os
import sys
import time
import urllib.error
import urllib.request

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
        st, _ = api("GET", "/auth/me", timeout=3)
        if st in (401, 200):
            print("后端已就绪（%.0fs）" % (i * 2))
            return True
        time.sleep(2)
    print("后端未就绪")
    return False


def remain_of(token, student_id, course_type_id):
    st, rows = api("GET", "/students/%s/course-hours" % student_id, token=token)
    if st != 200:
        return None
    for p in rows or []:
        if p.get("courseTypeId") == course_type_id:
            return f(p.get("remainHours"))
    return None


def main():
    if not wait_ready():
        return 1

    admin, _ = login("admin", "admin123")
    check("00 管理员登录", bool(admin))

    st, ct = api("POST", "/course-types", {
        "name": "自测类型_删假_" + TS, "deductHours": 1, "remark": "删除与补请假"
    }, token=admin)
    st, tc = api("POST", "/teachers", {
        "name": "自测老师_删假_" + TS, "phone": "13700001111", "company": "自测机构"
    }, token=admin)
    api("POST", "/teachers/%s/actions/create-account" % tc["id"],
        {"username": "tdl_" + TS, "password": "abc123"}, token=admin)
    teacher, _ = login("tdl_" + TS, "abc123")

    st, stu = api("POST", "/students", {
        "name": "自测学员_删假_" + TS, "phone": "13600001111"
    }, token=admin)
    api("POST", "/students/%s/actions/create-account" % stu["id"],
        {"username": "sdl_" + TS, "password": "abc123"}, token=admin)
    student, _ = login("sdl_" + TS, "abc123")
    api("POST", "/students/%s/actions/top_up" % stu["id"],
        {"courseTypeId": ct["id"], "hours": 8, "remark": "自测充值"}, token=admin)

    st, cz = api("POST", "/classes", {
        "name": "自测班级_删假_" + TS, "courseTypeId": ct["id"],
        "teacherId": tc["id"], "deductHours": None
    }, token=admin)
    api("POST", "/classes/%s/students" % cz["id"], {"studentId": stu["id"]}, token=admin)

    day1 = datetime.date.today() + datetime.timedelta(days=2)
    day2 = day1 + datetime.timedelta(days=7)
    day3 = day2 + datetime.timedelta(days=7)
    day4 = day3 + datetime.timedelta(days=7)

    def create_one(day, start, end):
        st, created = api("POST", "/lessons/actions/batch_create", {
            "clazzId": cz["id"], "teacherId": tc["id"],
            "fromDate": day.isoformat(), "toDate": day.isoformat(),
            "weekdays": [day.isoweekday()],
            "startTime": start, "endTime": end, "skipHolidays": False
        }, token=admin)
        ok = st == 200 and isinstance(created, list) and created
        return created[0]["id"] if ok else None, (st, created)

    lesson_del, detail = create_one(day1, "08:00:00", "09:00:00")
    check("01 准备待删除课次", bool(lesson_del), detail)

    # 老师不能删课
    st, deny = api("DELETE", "/lessons/%s" % lesson_del, token=teacher)
    check("02 老师删除课次必须 403", st == 403, (st, deny))

    st, deleted = api("DELETE", "/lessons/%s" % lesson_del, token=admin)
    check("03 管理员可删除排错的课次", st in (200, 204), (st, deleted))

    st, gone = api("GET", "/lessons/%s" % lesson_del, token=admin)
    check("04 删除后课次不存在", st == 404, (st, gone))

    # 已点名课次删除时必须把课时加回
    lesson_marked, detail = create_one(day2, "08:00:00", "09:00:00")
    check("05 准备已点名待删除课次", bool(lesson_marked), detail)
    before = remain_of(admin, stu["id"], ct["id"])
    api("POST", "/lessons/%s/attendance" % lesson_marked,
        {"items": [{"studentId": stu["id"], "status": "PRESENT"}]}, token=admin)
    after_mark = remain_of(admin, stu["id"], ct["id"])
    check("06 点名后课时已扣", before is not None and after_mark == round(before - 1, 2),
          (before, after_mark))

    st, deleted2 = api("DELETE", "/lessons/%s" % lesson_marked, token=admin)
    restored = remain_of(admin, stu["id"], ct["id"])
    check("07 删除已点名课次后课时加回",
          st in (200, 204) and restored == before, (st, deleted2, before, restored))

    # 点名后仍可补请假
    lesson_leave, detail = create_one(day3, "08:00:00", "09:00:00")
    check("08 准备补请假课次", bool(lesson_leave), detail)
    remain_before_leave = remain_of(admin, stu["id"], ct["id"])
    api("POST", "/lessons/%s/attendance" % lesson_leave,
        {"items": [{"studentId": stu["id"], "status": "PRESENT"}]}, token=admin)
    remain_after_present = remain_of(admin, stu["id"], ct["id"])
    check("09 补请假前已到课扣课时",
          remain_after_present == round(remain_before_leave - 1, 2),
          (remain_before_leave, remain_after_present))

    st, lv = api("POST", "/leave-requests",
                 {"lessonId": lesson_leave, "reason": "自测：点名后补请假"}, token=student)
    check("10 老师点名后学员仍可提交补请假",
          st == 200 and (lv or {}).get("status") == "PENDING", (st, lv))

    st, appr = api("POST", "/leave-requests/%s/actions/approve" % (lv or {}).get("id"),
                   {"remark": "同意补请假"}, token=teacher)
    check("11 老师可通过点名后的补请假",
          st == 200 and (appr or {}).get("status") == "APPROVED", (st, appr))

    remain_after_approve = remain_of(admin, stu["id"], ct["id"])
    check("12 补请假通过后已扣课时加回",
          remain_after_approve == remain_before_leave,
          (remain_before_leave, remain_after_approve))

    st, roster = api("GET", "/lessons/%s/roster" % lesson_leave, token=admin)
    row = [r for r in (roster or []) if r.get("studentId") == stu["id"]]
    check("13 补请假通过后考勤为 LEAVE",
          bool(row) and row[0].get("attendanceStatus") == "LEAVE", roster)

    # 缺勤后也可补请假
    lesson_absent, detail = create_one(day4, "08:00:00", "09:00:00")
    check("14 准备缺勤后补请假课次", bool(lesson_absent), detail)
    api("POST", "/lessons/%s/attendance" % lesson_absent,
        {"items": [{"studentId": stu["id"], "status": "ABSENT"}]}, token=admin)
    st, lv2 = api("POST", "/leave-requests",
                  {"lessonId": lesson_absent, "reason": "自测：缺勤后补请假"}, token=student)
    check("15 缺勤后学员仍可提交补请假",
          st == 200 and (lv2 or {}).get("status") == "PENDING", (st, lv2))
    st, appr2 = api("POST", "/leave-requests/%s/actions/approve" % (lv2 or {}).get("id"),
                    {"remark": "同意缺勤补请假"}, token=teacher)
    st, roster2 = api("GET", "/lessons/%s/roster" % lesson_absent, token=admin)
    row2 = [r for r in (roster2 or []) if r.get("studentId") == stu["id"]]
    check("16 缺勤补请假通过后考勤为 LEAVE",
          st == 200 and bool(row2) and row2[0].get("attendanceStatus") == "LEAVE",
          (st, appr2, roster2))

    passed = sum(1 for r in RESULTS if r["ok"])
    total = len(RESULTS)
    print("\n" + "=" * 60)
    print("专项自测：%d/%d 通过" % (passed, total))
    print("=" * 60)
    return 0 if passed == total else 2


if __name__ == "__main__":
    sys.exit(main())
