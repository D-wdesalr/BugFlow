import { defineStore } from 'pinia'
import { fetchMe, login as loginApi } from '@/api/auth'
import { SCOPE_KEY, TOKEN_KEY } from '@/api/http'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: null,
  }),

  getters: {
    roles: (state) => state.user?.roles || [],
    isAdmin() {
      return this.roles.some((item) => item.role === 'ADMIN')
    },
    isPmAnywhere() {
      return this.roles.some((item) => item.role === 'PM')
    },
    canManageProjects() {
      return this.isAdmin || this.isPmAnywhere
    },
    canManageUsers() {
      return this.isAdmin
    },
    primaryRoleLabel() {
      if (!this.roles.length) return '未加入团队'
      const priority = ['ADMIN', 'PM', 'DEV_MGR', 'DEVELOPER', 'TESTER']
      const sorted = [...this.roles].sort(
        (a, b) => priority.indexOf(a.role) - priority.indexOf(b.role),
      )
      return sorted[0]?.roleLabel || '团队成员'
    },
    roleSummary() {
      return this.roles.map((item) => `${item.teamName} · ${item.roleLabel}`)
    },
  },

  actions: {
    async login(payload) {
      const result = await loginApi(payload)
      this.token = result.token
      this.user = result.user
      localStorage.setItem(TOKEN_KEY, result.token)
      return result
    },

    async fetchMe() {
      this.user = await fetchMe()
      return this.user
    },

    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(SCOPE_KEY)
    },
  },
})
