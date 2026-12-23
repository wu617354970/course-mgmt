import axios from 'axios'
import { ElMessage } from 'element-plus'

// 本地默认 /api/v1；生产构建通过 VITE_API_BASE 切到 /course-mgmt/api/v1
const apiBase = import.meta.env.VITE_API_BASE || '/api/v1'
const http = axios.create({ baseURL: apiBase, timeout: 15000 })

http.interceptors.request.use((cfg) => {
  const token = localStorage.getItem('token')
  if (token) {
    cfg.headers = cfg.headers || {}
    cfg.headers.Authorization = `Bearer ${token}`
  }
  return cfg
})

http.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const status = err.response?.status
    const body = err.response?.data
    const msg = body?.message || err.message || '请求失败'
    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (location.hash.indexOf('/login') < 0) {
        location.hash = '#/login'
      }
    }
    ElMessage.error(body?.details ? `${msg}（${JSON.stringify(body.details)}）` : msg)
    return Promise.reject(err)
  }
)

export default http
