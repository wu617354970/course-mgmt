# -*- coding: utf-8 -*-
"""
D35 专项自测：批量排课自动跳过法定节假日
跑法：py scripts\\verify-d35.py
前置：MySQL 3306、后端 8082 已起；库里 holiday 表有 2027-01-01~03 / 2027-02-06
说明：本脚本会造 2026-12-28 ~ 2027-01-10 的测试课次，结束时自动删掉。
"""
import json
import os
import subprocess
import sys
import urllib.error
import urllib.request

BASE = os.environ.get("API_BASE", "http://127.0.0.1:8082/api/v1")
MYSQL = r"H:\mysql8.4\bin\mysql.exe"
DB = ["-h127.0.0.1", "-P3306", "-ucourse", "-pcourse123",
      "--default-character-set=utf8mb4", "course_mgmt", "-N", "-B"]
FROM, TO = "2026-12-28", "2027-01-10"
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
    print(("[PASS] " if ok else "[FAIL] ") + name + ("" if ok else "   <- " + str(detail)[:400]))


def cleanup():
    sql("DELETE l FROM lesson l JOIN clazz c ON c.id = l.clazz_id "
        "WHERE l.lesson_date BETWEEN '%s' AND '%s'" % (FROM, TO))


def main():
    st, body = api("POST", "/auth/login", {"username": "admin", "password": "admin123"})
    if st != 200:
        print("登录失败", st, body)
        sys.exit(1)
    admin = body["token"]

    holidays = sql("SELECT holiday_date, name FROM holiday ORDER BY holiday_date").split("\n")
    print("=" * 60)
    print("库里的法定节假日：")
    for line in holidays:
        if line.strip():
            print("   ", line.replace("\t", "  "))
    print("=" * 60)

    # 找 UP英语 班级（周五/周六都在家；周六 = 元旦假期里正好有 1/2）
    st, clazzes = api("GET", "/classes?offset=0&limit=20", token=admin)
    clazz = next(c for c in clazzes["data"] if c["name"] == "UP英语")

    cleanup()

    # ---------- ① 默认跳过节假日 ----------
    st, res = api("POST", "/lessons/actions/batch_create", {
        "clazzId": clazz["id"],
        "fromDate": FROM, "toDate": TO,
        "weekdays": [6],
        "startTime": "13:30:00", "endTime": "15:30:00",
    }, token=admin)
    got = [x["lessonDate"] for x in (res or [])] if isinstance(res, list) else []
    check("① 跨元旦排周六（默认跳过节假日）→ 只生成 1 节 2027-01-09",
          st == 200 and got == ["2027-01-09"], (st, got, res))

    check("② 2027-01-02（元旦假期里的周六）确实没有课次",
          "2027-01-02" not in got, got)

    # ---------- ③ 显式关掉跳过 ----------
    cleanup()
    st, res2 = api("POST", "/lessons/actions/batch_create", {
        "clazzId": clazz["id"],
        "fromDate": FROM, "toDate": TO,
        "weekdays": [6],
        "startTime": "13:30:00", "endTime": "15:30:00",
        "skipHolidays": False,
    }, token=admin)
    got2 = [x["lessonDate"] for x in (res2 or [])] if isinstance(res2, list) else []
    check("③ 关掉「跳过节假日」（skipHolidays=false）→ 元旦当天也排上，共 2 节",
          st == 200 and got2 == ["2027-01-02", "2027-01-09"], (st, got2, res2))

    # ---------- ④ 区间内全是假日 → 明确报错 ----------
    cleanup()
    st, res3 = api("POST", "/lessons/actions/batch_create", {
        "clazzId": clazz["id"],
        "fromDate": "2027-01-01", "toDate": "2027-01-03",
        "weekdays": [5, 6, 7],
        "startTime": "13:30:00", "endTime": "15:30:00",
    }, token=admin)
    check("④ 区间内上课日全是法定节假日 → 400 ALL_ON_HOLIDAY（不静默生成 0 节）",
          st == 400 and (res3 or {}).get("code") == "ALL_ON_HOLIDAY", (st, res3))

    # ---------- ⑤ 普通区间不受影响（11 月没有节假日） ----------
    cleanup()
    st, res4 = api("POST", "/lessons/actions/batch_create", {
        "clazzId": clazz["id"],
        "fromDate": "2026-11-16", "toDate": "2026-11-29",
        "weekdays": [6],
        "startTime": "13:30:00", "endTime": "15:30:00",
    }, token=admin)
    got4 = [x["lessonDate"] for x in (res4 or [])] if isinstance(res4, list) else []
    check("⑤ 11 月两个周六（无节假日）→ 正常生成 2 节",
          st == 200 and got4 == ["2026-11-21", "2026-11-28"], (st, got4, res4))

    cleanup()
    st, res5 = api("POST", "/lessons/actions/batch_create", {
        "clazzId": clazz["id"],
        "fromDate": "2026-11-16", "toDate": "2026-11-29",
        "weekdays": [1], "startTime": "13:30:00", "endTime": "15:30:00",
    }, token=admin)
    sql("DELETE l FROM lesson l JOIN clazz c ON c.id = l.clazz_id "
        "WHERE l.lesson_date BETWEEN '2026-11-16' AND '2026-11-29'")
    print()
    print("=" * 60)
    print("自测结果：%d/%d 通过" % (len(PASS), len(PASS) + len(FAIL)))
    print("=" * 60)
    if FAIL:
        for x in FAIL:
            print("  [FAIL] " + x)
        sys.exit(1)


if __name__ == "__main__":
    cleanup()
    main()
