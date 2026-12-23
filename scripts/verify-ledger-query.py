# -*- coding: utf-8 -*-
"""
课时流水查询与分页自测。
用法：py scripts/verify-ledger-query.py
"""
import json
import os
import sys
import urllib.error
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
    student, _ = login("wty", "123456")
    check("01 学员可登录", bool(student), student)
    if not student:
        return 1

    st, all_ledgers = api("GET", "/hour-ledgers?offset=0&limit=15", token=student)
    rows = (all_ledgers or {}).get("data") or []
    total = (all_ledgers or {}).get("total") or 0
    check("02 流水分页返回 total", st == 200 and total >= len(rows), (st, all_ledgers))

    st, page2 = api("GET", "/hour-ledgers?offset=1&limit=1", token=student)
    page2_rows = (page2 or {}).get("data") or []
    check(
        "03 分页 offset/limit 生效",
        st == 200 and (page2 or {}).get("offset") == 1 and (page2 or {}).get("limit") == 1 and len(page2_rows) <= 1,
        (st, page2),
    )

    st, topup = api("GET", "/hour-ledgers?offset=0&limit=50&type=TOP_UP", token=student)
    topup_rows = (topup or {}).get("data") or []
    check(
        "04 按充值类型过滤",
        st == 200 and all(r.get("type") == "TOP_UP" for r in topup_rows),
        (st, topup_rows[:3]),
    )

    st, consume = api("GET", "/hour-ledgers?offset=0&limit=50&type=CONSUME", token=student)
    consume_rows = (consume or {}).get("data") or []
    check(
        "05 按消耗类型过滤",
        st == 200 and consume_rows and all(r.get("type") == "CONSUME" for r in consume_rows),
        (st, consume_rows[:3]),
    )

    sample = (consume_rows or rows or [{}])[0]
    course_type_id = sample.get("courseTypeId")
    if course_type_id:
        st, by_course = api(
            "GET",
            "/hour-ledgers?offset=0&limit=50&courseTypeId=%s" % course_type_id,
            token=student,
        )
        course_rows = (by_course or {}).get("data") or []
        check(
            "06 按课程类型过滤",
            st == 200 and course_rows and all(r.get("courseTypeId") == course_type_id for r in course_rows),
            (st, course_type_id, course_rows[:2]),
        )
    else:
        check("06 按课程类型过滤", False, "没有可用课程类型")

    created = (sample.get("createdAt") or "")[:10]
    if created:
        st, by_day = api(
            "GET",
            "/hour-ledgers?offset=0&limit=50&from=%s&to=%s" % (created, created),
            token=student,
        )
        day_rows = (by_day or {}).get("data") or []
        check(
            "07 按时间区间过滤",
            st == 200 and day_rows and all(str(r.get("createdAt") or "").startswith(created) for r in day_rows),
            (st, created, day_rows[:2]),
        )
        st, empty_day = api("GET", "/hour-ledgers?offset=0&limit=50&from=2000-01-01&to=2000-01-02", token=student)
        check("08 无匹配日期返回空列表", st == 200 and ((empty_day or {}).get("total") == 0), (st, empty_day))
    else:
        check("07 按时间区间过滤", False, "没有可用流水时间")
        check("08 无匹配日期返回空列表", False, "跳过")

    if course_type_id and created:
        st, mixed = api(
            "GET",
            "/hour-ledgers?offset=0&limit=50&type=CONSUME&courseTypeId=%s&from=%s&to=%s"
            % (course_type_id, created, created),
            token=student,
        )
        mixed_rows = (mixed or {}).get("data") or []
        check(
            "09 类型课程日期可组合查询",
            st == 200
            and all(
                r.get("type") == "CONSUME"
                and r.get("courseTypeId") == course_type_id
                and str(r.get("createdAt") or "").startswith(created)
                for r in mixed_rows
            ),
            (st, mixed_rows[:2]),
        )

    failed = [r for r in RESULTS if not r[1]]
    print("合计 %s 项，失败 %s 项" % (len(RESULTS), len(failed)))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
