import { defineStore } from 'pinia'
import { login as apiLogin, getMe, logout as apiLogout } from '@/api/auth'

export const ROLE_LABEL = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }

export function roleHome(role) {
  if (role === 'ADMIN') return '/admin/dashboard'
  if (role === 'TEACHER') return '/teacher/dashboard'
  if (role === 'STUDENT') return '/student/dashboard'
  return '/login'
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: (() => {
      try {
        return JSON.parse(localStorage.getItem('user') || 'null')
      } catch {
        return null
      }
    })(),
  }),
  getters: {
    role: (s) => s.user?.role || '',
    home: (s) => roleHome(s.user?.role),
  },
  actions: {
    async login(form) {
      const data = await apiLogin(form)
      this.token = data.token
      this.user = data.user
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(data.user))
      return data.user
    },
    async fetchMe() {
      const user = await getMe()
      this.user = user
      localStorage.setItem('user', JSON.stringify(user))
      return user
    },
    async logout() {
      try {
        await apiLogout()
      } catch {
        /* 忽略退出接口异常，本地照常清理 */
      }
      this.clear()
    },
    clear() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    },
  },
})