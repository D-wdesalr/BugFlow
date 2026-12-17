import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useScopeStore } from '@/stores/scope'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true },
  },
  {
    path: '/',
    component: () => import('@/layouts/AppLayout.vue'),
    redirect: '/issues',
    children: [
      {
        path: 'issues',
        name: 'issues',
        component: () => import('@/views/IssuesView.vue'),
      },
      {
        path: 'issues/:id',
        name: 'issue-detail',
        component: () => import('@/views/IssueDetailView.vue'),
        props: true,
      },
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
      },
      {
        path: 'projects',
        name: 'projects',
        component: () => import('@/views/ProjectsView.vue'),
        meta: { requires: 'manage' },
      },
      {
        path: 'projects/:id',
        name: 'project-detail',
        component: () => import('@/views/ProjectDetailView.vue'),
        props: true,
        meta: { requires: 'manage' },
      },
      {
        path: 'teams',
        name: 'teams',
        component: () => import('@/views/TeamsView.vue'),
        meta: { requires: 'manage' },
      },
      {
        path: 'teams/:id',
        name: 'team-detail',
        component: () => import('@/views/TeamDetailView.vue'),
        props: true,
        meta: { requires: 'manage' },
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/UsersView.vue'),
        meta: { requires: 'admin' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/issues',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (to.meta.public) {
    return true
  }

  if (!auth.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!auth.user) {
    try {
      await auth.fetchMe()
    } catch {
      auth.logout()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  if (to.meta.requires === 'manage' && !auth.canManageProjects) {
    return { path: '/issues' }
  }

  if (to.meta.requires === 'admin' && !auth.canManageUsers) {
    return { path: '/issues' }
  }

  const scope = useScopeStore()
  if (!scope.ready) {
    await scope.ensureReady()
  }

  return true
})

export default router
