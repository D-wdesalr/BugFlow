<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { dashboardSummary } from '@/api/dashboard'
import { useAuthStore } from '@/stores/auth'
import { useScopeStore } from '@/stores/scope'
import ScopeDialog from '@/components/ScopeDialog.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { initials } from '@/utils/format'

const auth = useAuthStore()
const scope = useScopeStore()
const route = useRoute()
const router = useRouter()

const scopeVisible = ref(false)
const mobileOpen = ref(false)
const pending = ref(0)

const ICONS = {
  issues:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="3" y="3" width="18" height="18" rx="4"/><path d="M8 8h8M8 12h8M8 16h5"/></svg>',
  dashboard:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 19V9M10 19V5M16 19v-7M22 19H2"/></svg>',
  projects:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 7a2 2 0 0 1 2-2h4l2 2h6a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z"/></svg>',
  teams:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="9" cy="8" r="3"/><path d="M3 19c0-3 2.7-5 6-5s6 2 6 5"/><path d="M16 6.5a3 3 0 0 1 0 5M17.5 19c0-2-.8-3.6-2.4-4.4"/></svg>',
  users:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="4" y="3" width="16" height="18" rx="3"/><circle cx="12" cy="10" r="2.4"/><path d="M8 17c0-2 1.8-3 4-3s4 1 4 3"/></svg>',
}

const navItems = computed(() => {
  const items = [
    { key: 'issues', label: '工单管理', to: '/issues', icon: ICONS.issues, badge: pending.value },
    { key: 'dashboard', label: '数据看板', to: '/dashboard', icon: ICONS.dashboard },
  ]
  if (auth.canManageProjects) {
    items.push(
      { key: 'projects', label: '项目管理', to: '/projects', icon: ICONS.projects },
      { key: 'teams', label: '团队管理', to: '/teams', icon: ICONS.teams },
    )
  }
  if (auth.canManageUsers) {
    items.push({ key: 'users', label: '用户管理', to: '/users', icon: ICONS.users })
  }
  return items
})

const activeKey = computed(() => {
  const map = {
    'issue-detail': 'issues',
    'project-detail': 'projects',
    'team-detail': 'teams',
  }
  return map[route.name] || route.name
})

const projectName = computed(() => scope.currentProject?.name || '未选择项目')
const versionName = computed(() => scope.currentVersion?.name || '未选择版本')

async function loadPending() {
  if (!scope.projectId || !scope.versionId) {
    pending.value = 0
    return
  }
  try {
    const data = await dashboardSummary({
      projectId: scope.projectId,
      versionId: scope.versionId,
    })
    pending.value = data.pending
  } catch {
    pending.value = 0
  }
}

async function logout() {
  try {
    await ElMessageBox.confirm('退出后需要重新登录，确定继续？', '退出登录', {
      confirmButtonText: '退出登录',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  auth.logout()
  scope.reset()
  ElMessage.success('已退出登录')
  router.replace('/login')
}

onMounted(async () => {
  if (!scope.ready) {
    await scope.ensureReady()
  }
  loadPending()
})

watch(() => [scope.projectId, scope.versionId], loadPending)
watch(
  () => route.fullPath,
  () => {
    mobileOpen.value = false
  },
)
</script>

<template>
  <div class="shell">
    <aside class="sidebar" :class="{ open: mobileOpen }">
      <div class="sb-brand">
        <div class="sb-logo">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#8fa9e8" stroke-width="1.8">
            <rect x="3" y="7" width="18" height="12" rx="3" />
            <path d="M7.5 11.5h6M7.5 15h9" />
          </svg>
        </div>
        <div>
          <div class="sb-name">BugFlow</div>
          <div class="sb-tag">ISSUE TRACKING</div>
        </div>
      </div>

      <nav class="sb-nav">
        <div class="sb-group">工作台</div>
        <router-link
          v-for="item in navItems"
          :key="item.key"
          :to="item.to"
          class="nav-item"
          :class="{ active: activeKey === item.key }"
        >
          <span v-html="item.icon" style="display: inline-flex" />
          <span>{{ item.label }}</span>
          <span
            v-if="item.key === 'issues'"
            class="nav-badge"
            :class="{ hot: pending > 8 }"
          >{{ item.badge }}</span>
        </router-link>

        <div class="sb-group">当前范围</div>
        <div class="sb-scope">
          <div class="sb-scope-label">项目</div>
          <div class="sb-scope-value">{{ projectName }}</div>
          <div class="sb-scope-label" style="margin-top: 8px">版本</div>
          <div class="sb-scope-value">
            {{ versionName }}
            <template v-if="scope.currentVersion"> · {{ scope.currentVersion.issueCount }} 条工单</template>
          </div>
          <button type="button" class="sb-scope-btn" @click="scopeVisible = true">
            切换项目与版本
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="10" height="10">
              <path d="M6 9l6 6 6-6" />
            </svg>
          </button>
        </div>
      </nav>

      <div class="sb-foot">
        <UserAvatar :name="auth.user?.name" />
        <div class="sb-user">
          <div class="sb-user-name">{{ auth.user?.name || '未登录' }}</div>
          <div class="sb-user-role">{{ auth.primaryRoleLabel }} · {{ auth.user?.username }}</div>
        </div>
        <button type="button" class="icon-btn" title="退出登录" style="color: #8497af" @click="logout">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <path d="M9 5H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h3M15 8l4 4-4 4M19 12H9" />
          </svg>
        </button>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <button type="button" class="menu-btn" aria-label="展开菜单" @click="mobileOpen = !mobileOpen">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M3 6h18M3 12h18M3 18h18" />
          </svg>
        </button>

        <div class="crumbs">
          <button type="button" class="scope-btn" title="切换项目与版本" @click="scopeVisible = true">
            <i class="dot"></i><span class="nm">{{ projectName }}</span>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6" /></svg>
          </button>
          <span class="crumb-sep">/</span>
          <button type="button" class="scope-btn" title="切换项目与版本" @click="scopeVisible = true">
            <span class="nm">{{ versionName }}</span>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6" /></svg>
          </button>
        </div>

        <div class="top-actions">
          <span class="demo-chip">JWT · 团队角色鉴权</span>
          <span class="top-divider"></span>
          <el-dropdown trigger="click">
            <button type="button" class="role-btn">
              <span class="avatar">{{ initials(auth.user?.name) }}</span>
              <span class="who">
                <b>{{ auth.user?.name }}</b>
                <span>{{ auth.primaryRoleLabel }}</span>
              </span>
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 9l6 6 6-6" /></svg>
            </button>
            <template #dropdown>
              <div class="top-user-menu">
                <div class="um-title">当前身份（来自团队成员角色）</div>
                <div v-for="item in auth.roles" :key="item.teamId" class="um-role">
                  {{ item.teamName }} · {{ item.roleLabel }}
                </div>
                <div v-if="!auth.roles.length" class="um-role">尚未加入任何团队</div>
                <button type="button" class="um-action" @click="logout">退出登录</button>
              </div>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="page">
        <router-view />
      </main>
    </div>

    <ScopeDialog v-model="scopeVisible" />
  </div>
</template>
