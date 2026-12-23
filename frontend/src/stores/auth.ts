import { defineStore } from 'pinia'
import { authApi } from '../api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null') as any
  }),
  getters: {
    role: (s) => s.user?.role || '',
    displayName: (s) => s.user?.displayName || '',
    teacherId: (s) => s.user?.teacherId || null,
    studentId: (s) => s.user?.studentId || null
  },
  actions: {
    async login(username: string, password: string) {
      const data: any = await authApi.login({ username, password })
      this.token = data.token
      this.user = data
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(data))
      return data
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})
