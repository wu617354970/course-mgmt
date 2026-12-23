# -*- coding: utf-8 -*-
"""
请假审批范围自测：
学员给某位排课老师请假后，只有该老师和管理员能看到并审批；
其他老师看不到、不能批；学员只能看自己的进度，不能审批。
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
    print("后端未就绪：请确认后端已在 8082 启动")
    return False


def ids_of(payload):
    return [row.get("id") for row in ((payload or {}).get("data") or [])]


def pending_of(token):
    st, ov = api("GET", "/stats/overview", token=token)
    if st != 200:
        return None
    return (ov or {}).get("pendingLeaves")


def main():
    if not wait_ready():
        return 1

    admin, _ = login("admin", "admin123")
    check("00 管理员可登录", bool(admin))
    if not admin:
        return 1

    # 准备两名老师、两门课、一名同时在两个班的学员
    st, ct_a = api("POST", "/course-types", {
        "name": "自测请假范围A_" + TS, "deductHours": 1, "remark": "请假范围"
    }, token=admin)
    st, ct_b = api("POST", "/course-types", {
        "name": "自测请假范围B_" + TS, "deductHours": 1, "remark": "请假范围"
    }, token=admin)
    check("01 创建两门上课类型", bool(ct_a and ct_a.get("id") and ct_b and ct_b.get("id")), (ct_a, ct_b))

    st, t_a = api("POST", "/teachers", {
        "name": "自测排课老师A_" + TS, "phone": "13700001001", "company": "范围机构A"
    }, token=admin)
    st, t_b = api("POST", "/teachers", {
        "name": "自测排课老师B_" + TS, "phone": "13700001002", "company": "范围机构B"
    }, token=admin)
    check("02 创建两名老师", bool(t_a and t_a.get("id") and t_b and t_b.get("id")), (t_a, t_b))

    api("POST", "/teachers/%s/actions/create-account" % t_a["id"],
        {"username": "tls_a_" + TS, "password": "abc123"}, token=admin)
    api("POST", "/teachers/%s/actions/create-account" % t_b["id"],
        {"username": "tls_b_" + TS, "password": "abc123"}, token=admin)
    token_a, _ = login("tls_a_" + TS, "abc123")
    token_b, _ = login("tls_b_" + TS, "abc123")
    check("03 两名老师账号可登录", bool(token_a and token_b))

    st, stu = api("POST", "/students", {
        "name": "自测跨班学员_" + TS, "phone": "13600001001"
    }, token=admin)
    api("POST", "/students/%s/actions/create-account" % stu["id"],
        {"username": "sls_" + TS, "password": "abc123"}, token=admin)
    token_s, _ = login("sls_" + TS, "abc123")
    check("04 跨班学员账号可登录", bool(token_s and stu and stu.get("id")), stu)

    api("POST", "/students/%s/actions/top_up" % stu["id"],
        {"courseTypeId": ct_a["id"], "hours": 10, "remark": "请假范围A"}, token=admin)
    api("POST", "/students/%s/actions/top_up" % stu["id"],
        {"courseTypeId": ct_b["id"], "hours": 10, "remark": "请假范围B"}, token=admin)

    st, cz_a = api("POST", "/classes", {
        "name": "自测请假班A_" + TS, "courseTypeId": ct_a["id"],
        "teacherId": t_a["id"], "deductHours": None
    }, token=admin)
    st, cz_b = api("POST", "/classes", {
        "name": "自测请假班B_" + TS, "courseTypeId": ct_b["id"],
        "teacherId": t_b["id"], "deductHours": None
    }, token=admin)
    api("POST", "/classes/%s/students" % cz_a["id"], {"studentId": stu["id"]}, token=admin)
    api("POST", "/classes/%s/students" % cz_b["id"], {"studentId": stu["id"]}, token=admin)
    check("05 学员同时进入两名老师的班", bool(cz_a and cz_a.get("id") and cz_b and cz_b.get("id")), (cz_a, cz_b))

    tomorrow = datetime.date.today() + datetime.timedelta(days=1)
    day_after = tomorrow + datetime.timedelta(days=1)
    # 两班错开上课日，避免范围请假被另一张请假单的日期重叠拦住
    st, created_a = api("POST", "/lessons/actions/batch_create", {
        "clazzId": cz_a["id"], "fromDate": tomorrow.isoformat(),
        "toDate": (tomorrow + datetime.timedelta(days=8)).isoformat(),
        "weekdays": [tomorrow.isoweekday()], "startTime": "10:00:00", "endTime": "11:00:00"
    }, token=admin)
    st, created_b = api("POST", "/lessons/actions/batch_create", {
        "clazzId": cz_b["id"], "fromDate": day_after.isoformat(),
        "toDate": (day_after + datetime.timedelta(days=8)).isoformat(),
        "weekdays": [day_after.isoweekday()], "startTime": "14:00:00", "endTime": "15:00:00"
    }, token=admin)
    lesson_a = created_a[0]["id"] if isinstance(created_a, list) and created_a else None
    lesson_b = created_b[0]["id"] if isinstance(created_b, list) and created_b else None
    check("06 两班都排出课次", bool(lesson_a and lesson_b), (created_a, created_b))

    pending_b_before = pending_of(token_b)

    st, leave = api("POST", "/leave-requests", {
        "lessonId": lesson_a, "reason": "自测：只给排课老师A请假"
    }, token=token_s)
    leave_id = (leave or {}).get("id")
    check("07 学员可向排课老师A的课次提交请假",
          st == 200 and leave_id and leave.get("status") == "PENDING", (st, leave))

    st, list_a = api("GET", "/leave-requests?offset=0&limit=50&status=PENDING", token=token_a)
    st, list_b = api("GET", "/leave-requests?offset=0&limit=50&status=PENDING", token=token_b)
    st, list_admin = api("GET", "/leave-requests?offset=0&limit=50&status=PENDING", token=admin)
    st, list_s = api("GET", "/leave-requests?offset=0&limit=50", token=token_s)

    check("08 被排课老师A能看到该请假", leave_id in ids_of(list_a), list_a)
    check("09 其他老师B看不到该请假", leave_id not in ids_of(list_b), list_b)
    check("10 管理员能看到该请假", leave_id in ids_of(list_admin), list_admin)
    check("11 学员只能看到自己的请假进度",
          leave_id in ids_of(list_s) and all(r.get("studentId") == stu["id"] for r in ((list_s or {}).get("data") or [])),
          list_s)

    pending_b_after = pending_of(token_b)
    pending_a_after = pending_of(token_a)
    check("12 其他老师B首页待审批数不包含该请假",
          pending_b_before == pending_b_after, (pending_b_before, pending_b_after))
    check("13 排课老师A首页待审批数包含该请假",
          (pending_a_after or 0) >= 1, pending_a_after)

    st, deny_b = api("POST", "/leave-requests/%s/actions/approve" % leave_id,
                     {"remark": "其他老师越权"}, token=token_b)
    check("14 其他老师B审批应被拒绝",
          st in (403, 404) and (deny_b or {}).get("code") in ("FORBIDDEN", "LEAVE_NOT_FOUND"),
          (st, deny_b))

    st, deny_s = api("POST", "/leave-requests/%s/actions/approve" % leave_id,
                     {"remark": "学员越权"}, token=token_s)
    check("15 学员不能审批请假", st == 403, (st, deny_s))

    st, still = api("GET", "/leave-requests?offset=0&limit=50&status=PENDING", token=admin)
    still_row = next((r for r in ((still or {}).get("data") or []) if r.get("id") == leave_id), None)
    check("16 越权审批失败后请假仍为待审批",
          still_row and still_row.get("status") == "PENDING", still_row)

    st, ok_a = api("POST", "/leave-requests/%s/actions/approve" % leave_id,
                   {"remark": "排课老师同意"}, token=token_a)
    check("17 被排课老师A可以审批通过",
          st == 200 and (ok_a or {}).get("status") == "APPROVED", (st, ok_a))

    # 范围请假同样只给该班排课老师
    range_start = day_after.isoformat()
    range_end = (day_after + datetime.timedelta(days=8)).isoformat()
    st, leave_range = api("POST", "/leave-requests", {
        "clazzId": cz_b["id"], "startDate": range_start, "endDate": range_end,
        "reason": "自测：范围请假只给老师B"
    }, token=token_s)
    range_id = (leave_range or {}).get("id")
    check("18 学员可提交老师B班级的范围请假",
          st == 200 and range_id and leave_range.get("status") == "PENDING", (st, leave_range))

    st, list_a2 = api("GET", "/leave-requests?offset=0&limit=50&status=PENDING", token=token_a)
    st, list_b2 = api("GET", "/leave-requests?offset=0&limit=50&status=PENDING", token=token_b)
    check("19 范围请假对排课老师B可见", range_id in ids_of(list_b2), list_b2)
    check("20 范围请假对其他老师A不可见", range_id not in ids_of(list_a2), list_a2)

    st, deny_a = api("POST", "/leave-requests/%s/actions/reject" % range_id,
                     {"remark": "老师A越权驳回"}, token=token_a)
    check("21 其他老师A不能驳回老师B的范围请假",
          st in (403, 404) and (deny_a or {}).get("code") in ("FORBIDDEN", "LEAVE_NOT_FOUND"),
          (st, deny_a))

    st, ok_admin = api("POST", "/leave-requests/%s/actions/approve" % range_id,
                       {"remark": "管理员代审"}, token=admin)
    check("22 管理员可以审批任意请假",
          st == 200 and (ok_admin or {}).get("status") == "APPROVED", (st, ok_admin))

    failed = [r for r in RESULTS if not r["ok"]]
    print("")
    print("合计 %s 条，失败 %s 条" % (len(RESULTS), len(failed)))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
