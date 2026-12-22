import { defineStore } from 'pinia'
import { login as loginApi, getMe, getUnreadCount } from '../api'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('codehive_token') || '',
    user: JSON.parse(localStorage.getItem('codehive_user') || 'null'),
    unread: 0,
  }),
  getters: {
    role: (state) => state.user?.role || '',
    roleLabel: (state) => {
      const map = { ADMIN: '系统管理员', TEACHER: '任课教师', ASSISTANT: '助教', STUDENT: '学生' }
      return map[state.user?.role] || ''
    },
    homePath: (state) => {
      const r = state.user?.role
      if (r === 'ADMIN') return '/admin/dashboard'
      if (r === 'TEACHER' || r === 'ASSISTANT') return '/teacher/dashboard'
      return '/student/dashboard'
    },
    isStaff: (state) => ['ADMIN', 'TEACHER', 'ASSISTANT'].includes(state.user?.role),
  },
  actions: {
    async login(form) {
      const data = await loginApi(form)
      this.token = data.token
      this.user = data.user
      localStorage.setItem('codehive_token', data.token)
      localStorage.setItem('codehive_user', JSON.stringify(data.user))
      this.refreshUnread()
      return data
    },
    async fetchMe() {
      const user = await getMe()
      this.user = user
      localStorage.setItem('codehive_user', JSON.stringify(user))
      return user
    },
    async refreshUnread() {
      if (!this.token) return
      try {
        const data = await getUnreadCount()
        this.unread = data?.count || 0
      } catch (e) {
        /* ignore */
      }
    },
    logout() {
      this.token = ''
      this.user = null
      this.unread = 0
      localStorage.removeItem('codehive_token')
      localStorage.removeItem('codehive_user')
    },
  },
})