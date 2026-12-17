import { defineStore } from 'pinia'
import { listVersions, myProjects } from '@/api/project'
import { SCOPE_KEY } from '@/api/http'

function readSavedScope() {
  try {
    const raw = localStorage.getItem(SCOPE_KEY)
    return raw ? JSON.parse(raw) : {}
  } catch {
    return {}
  }
}

export const useScopeStore = defineStore('scope', {
  state: () => ({
    projects: [],
    versions: [],
    projectId: null,
    versionId: null,
    ready: false,
    loading: false,
    error: '',
  }),

  getters: {
    currentProject: (state) =>
      state.projects.find((item) => item.id === state.projectId) || null,
    currentVersion: (state) =>
      state.versions.find((item) => item.id === state.versionId) || null,
    hasVersion: (state) => Boolean(state.versionId),
  },

  actions: {
    persist() {
      localStorage.setItem(
        SCOPE_KEY,
        JSON.stringify({ projectId: this.projectId, versionId: this.versionId }),
      )
    },

    reset() {
      this.projects = []
      this.versions = []
      this.projectId = null
      this.versionId = null
      this.ready = false
      this.loading = false
      this.error = ''
      localStorage.removeItem(SCOPE_KEY)
    },

    /**
     * 登录后初始化：拉取“我参与的项目”，按本地保存的偏好恢复项目与版本。
     * 失败时记录 error，避免路由守卫陷入死循环。
     */
    async ensureReady(force = false) {
      if (this.loading) return
      if (this.ready && !force) return

      this.loading = true
      this.error = ''
      try {
        this.projects = await myProjects()
        const saved = readSavedScope()

        let projectId = saved.projectId
        if (!this.projects.some((item) => item.id === projectId)) {
          projectId = this.projects[0]?.id ?? null
        }
        this.projectId = projectId
        this.versions = projectId ? await listVersions(projectId) : []

        let versionId = saved.versionId
        if (!this.versions.some((item) => item.id === versionId)) {
          versionId = this.versions[0]?.id ?? null
        }
        this.versionId = versionId
        this.persist()
        this.ready = true
      } catch (error) {
        this.error = error.message
        this.ready = true
      } finally {
        this.loading = false
      }
    },

    async loadVersions(projectId) {
      this.versions = projectId ? await listVersions(projectId) : []
      return this.versions
    },

    async selectProject(projectId) {
      this.projectId = projectId
      const versions = await this.loadVersions(projectId)
      this.versionId = versions[0]?.id ?? null
      this.persist()
    },

    async switchScope(projectId, versionId) {
      this.projectId = projectId
      if (projectId !== this.currentProject?.id) {
        this.versions = await listVersions(projectId)
      }
      this.versionId = versionId
      this.persist()
    },

    /** 新建版本后刷新版本列表并切换到新版本 */
    async applyNewVersion(projectId, versionId) {
      this.projectId = projectId
      this.versions = await listVersions(projectId)
      this.versionId = versionId
      this.persist()
    },
  },
})
