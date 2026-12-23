# -*- coding: utf-8 -*-
"""
课时流水字段与课表筛选自测。
用法：py scripts/verify-ledger-filters.py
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
    student, stu_body = login("wty", "123456")
    teacher, _ = login("chelizi", "123456")
    admin, _ = login("admin", "admin123")
    check("01 学员和老师可登录", bool(student) and bool(teacher) and bool(admin), {"student": bool(student), "teacher": bool(teacher), "admin": bool(admin)})
    if not student:
        return 1

    sid = (stu_body or {}).get("studentId")
    st, ledgers = api("GET", "/hour-ledgers?offset=0&limit=200", token=student)
    rows = (ledgers or {}).get("data") or []
    check("02 学员流水接口成功", st == 200 and isinstance(rows, list), (st, ledgers))

    st, admin_ledgers = api("GET", "/hour-ledgers?offset=0&limit=200", token=admin)
    admin_rows = (admin_ledgers or {}).get("data") or []
    consume = [r for r in admin_rows if r.get("type") in ("CONSUME", "REVERSAL") and r.get("lessonId")]
    check(
        "03 消耗流水带课程类型和上课日期",
        st == 200 and bool(consume) and all(r.get("courseTypeName") and r.get("lessonDate") for r in consume),
        consume[:3],
    )

    st, classes = api("GET", "/students/%s/classes" % sid, token=student)
    check(
        "04 学员班级列表带 courseTypeId",
        st == 200 and isinstance(classes, list) and (not classes or all(c.get("courseTypeId") for c in classes)),
        (st, classes),
    )

    st, all_lessons = api("GET", "/my/lessons?offset=0&limit=200", token=student)
    lesson_rows = (all_lessons or {}).get("data") or []
    check("05 学员课表可查询", st == 200 and isinstance(lesson_rows, list), (st, all_lessons))
    check(
        "06 课次带类型班级老师字段",
        bool(lesson_rows)
        and all(r.get("courseTypeId") and r.get("clazzId") and r.get("teacherId") for r in lesson_rows),
        lesson_rows[:2],
    )

    sample = lesson_rows[0] if lesson_rows else {}
    if sample:
        st, by_type = api(
            "GET",
            "/my/lessons?offset=0&limit=200&courseTypeId=%s" % sample.get("courseTypeId"),
            token=student,
        )
        typed = (by_type or {}).get("data") or []
        check(
            "07 按类型筛选只返回该类型",
            st == 200 and typed and all(r.get("courseTypeId") == sample.get("courseTypeId") for r in typed),
            (st, len(typed), sample.get("courseTypeId")),
        )

        st, by_clazz = api(
            "GET",
            "/my/lessons?offset=0&limit=200&clazzId=%s" % sample.get("clazzId"),
            token=student,
        )
        clazzed = (by_clazz or {}).get("data") or []
        check(
            "08 按班级筛选只返回该班级",
            st == 200 and clazzed and all(r.get("clazzId") == sample.get("clazzId") for r in clazzed),
            (st, len(clazzed), sample.get("clazzId")),
        )

        st, by_teacher = api(
            "GET",
            "/my/lessons?offset=0&limit=200&teacherId=%s" % sample.get("teacherId"),
            token=student,
        )
        taught = (by_teacher or {}).get("data") or []
        check(
            "09 按老师筛选只返回该老师",
            st == 200 and taught and all(r.get("teacherId") == sample.get("teacherId") for r in taught),
            (st, len(taught), sample.get("teacherId")),
        )

        other_type = next((r.get("courseTypeId") for r in lesson_rows if r.get("courseTypeId") != sample.get("courseTypeId")), None)
        if other_type:
            st, mixed = api(
                "GET",
                "/my/lessons?offset=0&limit=200&courseTypeId=%s&clazzId=%s" % (other_type, sample.get("clazzId")),
                token=student,
            )
            mixed_rows = (mixed or {}).get("data") or []
            check("10 类型与班级组合筛选可交叉", st == 200 and mixed_rows == [], (st, mixed_rows[:2]))
        else:
            check("10 类型与班级组合筛选可交叉", True, "当前学员只有一种类型，跳过交叉空结果")

    if teacher:
        st, t_lessons = api("GET", "/my/lessons?offset=0&limit=200", token=teacher)
        t_rows = (t_lessons or {}).get("data") or []
        check("11 老师课表可查询", st == 200 and isinstance(t_rows, list), (st, t_lessons))
        if t_rows:
            t_sample = t_rows[0]
            st, t_filtered = api(
                "GET",
                "/my/lessons?offset=0&limit=200&clazzId=%s" % t_sample.get("clazzId"),
                token=teacher,
            )
            t_clazzed = (t_filtered or {}).get("data") or []
            check(
                "12 老师按班级筛选只返回该班级",
                st == 200 and t_clazzed and all(r.get("clazzId") == t_sample.get("clazzId") for r in t_clazzed),
                (st, len(t_clazzed)),
            )

    failed = [r for r in RESULTS if not r[1]]
    print("合计 %s 项，失败 %s 项" % (len(RESULTS), len(failed)))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
