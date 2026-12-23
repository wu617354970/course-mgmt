# -*- coding: utf-8 -*-
"""
代点名课次查询与分页自测。
用法：py scripts/verify-attendance-query.py
"""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

try:
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
except Exception:
    pass

BASE = os.environ.get("API_BASE", "http://127.0.0.1:8082/api/v1")
RESULTS = []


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
    RESULTS.append((name, bool(ok), detail))
    mark = "PASS" if ok else "FAIL"
    print("[%s] %s %s" % (mark, name, "" if ok else detail))


def login(username, password):
    st, body = api("POST", "/auth/login", {"username": username, "password": password})
    if st == 200 and body and body.get("token"):
        return body.get("token"), body
    return None, body


def main():
    admin, _ = login("admin", "admin123")
    check("01 管理员可登录", bool(admin), admin)
    if not admin:
        return 1

    st, page1 = api("GET", "/lessons?offset=0&limit=15", token=admin)
    rows = (page1 or {}).get("data") or []
    total = (page1 or {}).get("total") or 0
    check("02 默认分页返回 total", st == 200 and total >= len(rows) and len(rows) <= 15, (st, total, len(rows)))

    st, page2 = api("GET", "/lessons?offset=15&limit=15", token=admin)
    page2_rows = (page2 or {}).get("data") or []
    check(
        "03 第二页 offset 生效",
        st == 200 and (page2 or {}).get("offset") == 15 and (total <= 15 or len(page2_rows) > 0),
        (st, total, len(page2_rows)),
    )

    sample = rows[0] if rows else {}
    if sample.get("lessonDate"):
        day = sample["lessonDate"]
        st, by_day = api("GET", "/lessons?offset=0&limit=50&from=%s&to=%s" % (day, day), token=admin)
        day_rows = (by_day or {}).get("data") or []
        check(
            "04 按时间区间过滤",
            st == 200 and day_rows and all(r.get("lessonDate") == day for r in day_rows),
            (st, day, day_rows[:2]),
        )
    else:
        check("04 按时间区间过滤", False, "没有课次")

    if sample.get("clazzId"):
        st, by_clazz = api("GET", "/lessons?offset=0&limit=50&clazzId=%s" % sample["clazzId"], token=admin)
        clazz_rows = (by_clazz or {}).get("data") or []
        check(
            "05 按班级过滤",
            st == 200 and clazz_rows and all(r.get("clazzId") == sample["clazzId"] for r in clazz_rows),
            (st, sample["clazzId"], len(clazz_rows)),
        )
    else:
        check("05 按班级过滤", False, "没有班级")

    if sample.get("teacherId"):
        st, by_teacher = api("GET", "/lessons?offset=0&limit=50&teacherId=%s" % sample["teacherId"], token=admin)
        teacher_rows = (by_teacher or {}).get("data") or []
        check(
            "06 按老师过滤",
            st == 200 and teacher_rows and all(r.get("teacherId") == sample["teacherId"] for r in teacher_rows),
            (st, sample["teacherId"], len(teacher_rows)),
        )
    else:
        check("06 按老师过滤", False, "没有老师")

    company = sample.get("teacherCompany")
    if company:
        q = urllib.parse.quote(company)
        st, by_company = api("GET", "/lessons?offset=0&limit=50&company=%s" % q, token=admin)
        company_rows = (by_company or {}).get("data") or []
        check(
            "07 按所属公司过滤",
            st == 200 and company_rows and all(r.get("teacherCompany") == company for r in company_rows),
            (st, company, company_rows[:2]),
        )
    else:
        check("07 按所属公司过滤", False, "没有所属公司")

    if sample.get("status"):
        st, by_status = api("GET", "/lessons?offset=0&limit=50&status=%s" % sample["status"], token=admin)
        status_rows = (by_status or {}).get("data") or []
        check(
            "08 按状态过滤",
            st == 200 and status_rows and all(r.get("status") == sample["status"] for r in status_rows),
            (st, sample["status"], len(status_rows)),
        )
    else:
        check("08 按状态过滤", False, "没有状态")

    failed = [r for r in RESULTS if not r[1]]
    print("合计 %s 项，失败 %s 项" % (len(RESULTS), len(failed)))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
