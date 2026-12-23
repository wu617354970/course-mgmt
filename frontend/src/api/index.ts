import http from './http'

export const authApi = {
  login: (data: any) => http.post('/auth/login', data),
  me: () => http.get('/auth/me'),
  changePassword: (data: any) => http.post('/auth/password', data)
}

export const teacherApi = {
  list: (params: any) => http.get('/teachers', { params }),
  create: (data: any) => http.post('/teachers', data),
  patch: (id: number, data: any) => http.patch(`/teachers/${id}`, data),
  createAccount: (id: number, data: any) => http.post(`/teachers/${id}/actions/create-account`, data)
}

export const studentApi = {
  list: (params: any) => http.get('/students', { params }),
  /** 学员列表（D31）：一个课时包一行，含单价与剩余折合金额 */
  packageRows: (params: any) => http.get('/students/package-rows', { params }),
  create: (data: any) => http.post('/students', data),
  patch: (id: number, data: any) => http.patch(`/students/${id}`, data),
  topUp: (id: number, data: any) => http.post(`/students/${id}/actions/top_up`, data),
  adjust: (id: number, data: any) => http.post(`/students/${id}/actions/adjust_hours`, data),
  createAccount: (id: number, data: any) => http.post(`/students/${id}/actions/create-account`, data),
  /** 学员月度日历：档案 + 汇总 + 每日考勤 */
  calendar: (id: number, month: string) => http.get(`/students/${id}/calendar`, { params: { month } }),
  /** 学员所在班级（手工课消选班） */
  classes: (id: number) => http.get(`/students/${id}/classes`),
  /** 学员的课时包（每门课程一个余额，D29） */
  courseHours: (id: number) => http.get(`/students/${id}/course-hours`),
  /** 手工课消登记（补课 / 临时课 / 事后补录） */
  manualConsume: (id: number, data: any) => http.post(`/students/${id}/actions/manual-consume`, data),
  /** 待补课时凭证（D33）：请假落下的课 */
  makeupCredits: (id: number, params?: any) => http.get(`/students/${id}/makeup-credits`, { params }),
  /** 发起退费申请（D34）：只落单，不动账 */
  refund: (id: number, data: any) => http.post(`/students/${id}/actions/refund`, data)
}

export const refundApi = {
  list: (params: any) => http.get('/refunds', { params }),
  /** 审批退款：必须二次校验登录密码 */
  approve: (id: number, data: any) => http.post(`/refunds/${id}/actions/approve`, data),
  reject: (id: number, data: any) => http.post(`/refunds/${id}/actions/reject`, data)
}

export const courseTypeApi = {
  list: (params: any) => http.get('/course-types', { params }),
  create: (data: any) => http.post('/course-types', data),
  patch: (id: number, data: any) => http.patch(`/course-types/${id}`, data)
}

export const clazzApi = {
  list: (params: any) => http.get('/classes', { params }),
  create: (data: any) => http.post('/classes', data),
  patch: (id: number, data: any) => http.patch(`/classes/${id}`, data),
  roster: (id: number) => http.get(`/classes/${id}/students`),
  join: (id: number, data: any) => http.post(`/classes/${id}/students`, data),
  /** 修改入班时间，供历史补录 */
  updateJoinedAt: (id: number, studentId: number, data: any) =>
    http.patch(`/classes/${id}/students/${studentId}/joined-at`, data),
  leave: (id: number, studentId: number) => http.delete(`/classes/${id}/students/${studentId}`)
}

export const lessonApi = {
  list: (params: any) => http.get('/lessons', { params }),
  get: (id: number) => http.get(`/lessons/${id}`),
  my: (params: any) => http.get('/my/lessons', { params }),
  batchCreate: (data: any) => http.post('/lessons/actions/batch_create', data),
  patch: (id: number, data: any) => http.patch(`/lessons/${id}`, data),
  /** 删除排错的课次，已扣课时会先加回 */
  remove: (id: number) => http.delete(`/lessons/${id}`),
  roster: (id: number) => http.get(`/lessons/${id}/roster`),
  attendance: (id: number, data: any) => http.post(`/lessons/${id}/attendance`, data)
}

export const leaveApi = {
  list: (params: any) => http.get('/leave-requests', { params }),
  submit: (data: any) => http.post('/leave-requests', data),
  approve: (id: number, data: any) => http.post(`/leave-requests/${id}/actions/approve`, data),
  reject: (id: number, data: any) => http.post(`/leave-requests/${id}/actions/reject`, data)
}

export const ledgerApi = {
  list: (params: any) => http.get('/hour-ledgers', { params }),
  /** 修改充值流水的缴费时间 */
  updatePaidAt: (id: number, data: any) => http.patch(`/hour-ledgers/${id}/paid-at`, data),
  /** 修改充值、调账或消耗流水，并同步课时余额 */
  update: (id: number, data: any) => http.patch(`/hour-ledgers/${id}`, data),
  /** 删除流水，并按原账把课时和金额改回去 */
  remove: (id: number) => http.delete(`/hour-ledgers/${id}`)
}

export const statsApi = {
  overview: () => http.get('/stats/overview'),
  student: (id: number) => http.get(`/stats/students/${id}`)
}
