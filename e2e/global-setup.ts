import fs from 'node:fs'
import path from 'node:path'

/**
 * 全局数据准备：全部走真实 HTTP 接口。
 *
 * 做法：每次运行造一批**带 E2E_ 前缀**的独立数据（学员 + 班级 + 课次 + 账号），
 * 不碰种子数据，所以测试可以反复跑；清理用 sql/cleanup-e2e.sql。
 */
const API = process.env.E2E_API || 'http://127.0.0.1:8082/api/v1'
const STATE_FILE = path.join(__dirname, '.e2e-state.json')

type Json = any

async function call(method: string, url: string, token?: string, body?: Json): Promise<Json> {
  const res = await fetch(API + url, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: 'Bearer ' + token } : {})
    },
    body: body === undefined ? undefined : JSON.stringify(body)
  })
  const text = await res.text()
  const data = text ? JSON.parse(text) : null
  if (!res.ok) {
    throw new Error(`${method} ${url} -> ${res.status} ${JSON.stringify(data)}`)
  }
  return data
}

async function login(username: string, password: string): Promise<string> {
  const r = await call('POST', '/auth/login', undefined, { username, password })
  return r.token
}

function isoDow(d: Date): number {
  const w = d.getDay() // 0=Sun
  return w === 0 ? 7 : w
}

function ymd(d: Date): string {
  const p = (n: number) => (n < 10 ? '0' + n : '' + n)
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

export { STATE_FILE }

export default async function globalSetup() {
  const ts = String(Date.now()).slice(-6)
  const admin = await login('admin', 'admin123')

  // 1) 找（没有就建）E2E 专用课程：不依赖种子课程名，换种子也不会挂
  const cts = await call('GET', '/course-types?offset=0&limit=50', admin)
  const ensureCt = async (name: string, deductHours: number, unitPrice: number) => {
    const hit = cts.data.find((c: Json) => c.name === name)
    if (hit) return hit
    const created = await call('POST', '/course-types', admin,
      { name, deductHours, unitPrice, remark: 'E2E 专用课程（可删）' })
    cts.data.push(created)
    return created
  }
  const mathCt = await ensureCt('E2E数学', 1, 100)
  const engCt = await ensureCt('E2E英语', 2, 200)

  const teachers = await call('GET', '/teachers?offset=0&limit=50', admin)
  const t1 = teachers.data.find((t: Json) => t.name === '车厘子') || teachers.data[0]
  if (!t1) throw new Error('种子老师不存在')

  // 2) 测试学员（双课时包）+ 一个没有课时包的对照学员
  const student = await call('POST', '/students', admin,
    { name: `E2E学员_${ts}`, phone: '13600000099' })
  const empty = await call('POST', '/students', admin,
    { name: `E2E无包_${ts}`, phone: '13600000098' })

  // 3) 两门课各充一次（单价在请求里显式给，便于断言金额）
  await call('POST', `/students/${student.id}/actions/top_up`, admin,
    { courseTypeId: mathCt.id, hours: 2, unitPrice: 100, remark: 'E2E 充数学 2 课时 @100' })
  await call('POST', `/students/${student.id}/actions/top_up`, admin,
    { courseTypeId: engCt.id, hours: 3, unitPrice: 200, remark: 'E2E 充英语 3 课时 @200' })

  // 4) 专属班级（只放这一个学员）→ 点名不会影响其他学员
  const clazz = await call('POST', '/classes', admin,
    { name: `E2E数学班_${ts}`, courseTypeId: mathCt.id, teacherId: t1.id })
  await call('POST', `/classes/${clazz.id}/students`, admin, { studentId: student.id })

  // 5) 明天排一节课：从 08:00 开始逐个时段试，自动避开老师已有的课次
  //    （反复跑测试时旧课次还在，写死 21:00 会撞 TEACHER_TIME_CONFLICT）
  const tomorrow = new Date()
  tomorrow.setDate(tomorrow.getDate() + 1)
  const pad = (n: number) => (n < 10 ? '0' + n : '' + n)
  const slots: [string, string][] = []
  for (let h = 8; h <= 22; h++) {
    slots.push([`${pad(h)}:00:00`, `${pad(h + 1)}:00:00`])
  }
  let lessons: Json = null
  let booked: string = ''
  for (const [startTime, endTime] of slots) {
    try {
      lessons = await call('POST', '/lessons/actions/batch_create', admin, {
        clazzId: clazz.id,
        fromDate: ymd(tomorrow),
        toDate: ymd(tomorrow),
        weekdays: [isoDow(tomorrow)],
        startTime,
        endTime
      })
      booked = `${startTime.slice(0, 5)}-${endTime.slice(0, 5)}`
      break
    } catch (e) {
      // 该时段老师已有课，换下一个
    }
  }
  if (!lessons || !lessons.length) throw new Error('排课失败：明天 08:00-23:00 找不到老师的空闲时段')

  // 6) 学员登录账号（用于学员端用例）
  const username = `e2e_${ts}`
  const password = 'e2e12345'
  await call('POST', `/students/${student.id}/actions/create-account`, admin, { username, password })

  const state = {
    ts,
    baseURL: process.env.E2E_BASE_URL || 'http://127.0.0.1:5175',
    api: API,
    adminToken: admin,
    studentId: student.id,
    studentName: student.name,
    emptyStudentId: empty.id,
    emptyStudentName: empty.name,
    mathCtId: mathCt.id,
    mathCtName: mathCt.name,
    mathCtPrice: Number(mathCt.unitPrice),
    engCtId: engCt.id,
    engCtName: engCt.name,
    engCtPrice: Number(engCt.unitPrice),
    clazzId: clazz.id,
    clazzName: clazz.name,
    teacherName: t1.name,
    lessonId: lessons[0].id,
    lessonDate: lessons[0].lessonDate,
    lessonTime: booked,
    studentUsername: username,
    studentPassword: password
  }
  fs.writeFileSync(STATE_FILE, JSON.stringify(state, null, 2), 'utf8')
  // eslint-disable-next-line no-console
  console.log(`[global-setup] 已创建测试数据：${state.studentName}（id=${state.studentId}）班级 ${state.clazzName} 课次 ${state.lessonDate} ${booked}`)
}
