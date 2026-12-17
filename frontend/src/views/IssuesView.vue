<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { favoriteIssue, listIssues } from '@/api/issue'
import { useAuthStore } from '@/stores/auth'
import { useScopeStore } from '@/stores/scope'
import { PRIORITY_META, PRIORITY_ORDER, STATUS_META, STATUS_ORDER, roleOfTeam } from '@/utils/constants'
import { formatDateTime } from '@/utils/format'
import EmptyState from '@/components/EmptyState.vue'
import PriorityTag from '@/components/PriorityTag.vue'
import StarButton from '@/components/StarButton.vue'
import StatusPill from '@/components/StatusPill.vue'
import IssueCreateDialog from '@/components/IssueCreateDialog.vue'

const auth = useAuthStore()
const scope = useScopeStore()
const router = useRouter()

const filters = reactive({ status: '', priority: '', quick: 'all', keyword: '' })
const page = ref(1)
const size = 20
const rows = ref([])
const total = ref(0)
const pages = ref(1)
const loading = ref(false)
const createVisible = ref(false)
const counts = reactive({ all: 0, mine: 0, created: 0, fav: 0 })

const versionRole = computed(() => roleOfTeam(auth.user, scope.currentVersion?.teamId))
const canCreate = computed(() => versionRole.value === 'TESTER')
const hasFilter = computed(() => Boolean(filters.status || filters.priority))

const quickTabs = [
  { key: 'all', label: '全部' },
  { key: 'mine', label: '指派给我' },
  { key: 'created', label: '我创建的' },
  { key: 'fav', label: '我收藏的' },
]

const pageItems = computed(() => {
  const count = pages.value
  if (count <= 5) {
    return Array.from({ length: count }, (_, index) => index + 1)
  }
  const start = Math.max(1, Math.min(page.value - 2, count - 4))
  return Array.from({ length: 5 }, (_, index) => start + index)
})

async function load() {
  if (!scope.versionId) {
    rows.value = []
    total.value = 0
    pages.value = 1
    return
  }
  loading.value = true
  try {
    const data = await listIssues({
      projectId: scope.projectId,
      versionId: scope.versionId,
      status: filters.status || undefined,
      priority: filters.priority || undefined,
      quick: filters.quick,
      keyword: filters.keyword.trim() || undefined,
      page: page.value,
      size,
    })
    rows.value = data.records || []
    total.value = data.total || 0
    pages.value = Math.max(1, data.pages || 1)
    if (page.value > pages.value) {
      page.value = pages.value
      await load()
    }
  } catch (error) {
    rows.value = []
    total.value = 0
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}

async function loadCounts() {
  if (!scope.versionId) return
  const base = {
    projectId: scope.projectId,
    versionId: scope.versionId,
    size: 1,
    status: filters.status || undefined,
    priority: filters.priority || undefined,
    keyword: filters.keyword.trim() || undefined,
  }
  try {
    const totals = await Promise.all(
      ['all', 'mine', 'created', 'fav'].map((quick) =>
        listIssues({ ...base, quick }).then((data) => data.total || 0),
      ),
    )
    counts.all = totals[0]
    counts.mine = totals[1]
    counts.created = totals[2]
    counts.fav = totals[3]
  } catch {
    /* 计数失败不影响列表 */
  }
}

function applyFilters() {
  page.value = 1
  load()
  loadCounts()
}

function clearFilters() {
  filters.status = ''
  filters.priority = ''
  applyFilters()
}

function goPage(target) {
  if (target < 1 || target > pages.value || target === page.value) return
  page.value = target
  load()
}

async function toggleFavorite(row) {
  const next = !row.favorite
  try {
    await favoriteIssue(row.id, next)
    row.favorite = next
    ElMessage.success(next ? `已收藏 ${row.issueNo}` : `已取消收藏 ${row.issueNo}`)
    loadCounts()
    if (filters.quick === 'fav') load()
  } catch (error) {
    ElMessage.error(error.message)
  }
}

function openIssue(row) {
  router.push(`/issues/${row.id}`)
}

function onScopeChanged() {
  filters.status = ''
  filters.priority = ''
  filters.quick = 'all'
  filters.keyword = ''
  page.value = 1
  load()
  loadCounts()
}

function onCreated() {
  filters.quick = 'all'
  filters.status = ''
  filters.priority = ''
  filters.keyword = ''
  page.value = 1
  load()
  loadCounts()
  // 分类算法异步回写，稍后刷新一次以展示算法标注的分类
  setTimeout(() => {
    load()
    loadCounts()
  }, 1600)
}

onMounted(() => {
  load()
  loadCounts()
})

watch(() => scope.versionId, onScopeChanged)
</script>

<template>
  <div v-if="!scope.currentVersion" class="page-head">
    <div>
      <h1 class="page-title">工单管理</h1>
      <p class="page-desc">当前项目还没有可用版本，无法查看与提交工单</p>
    </div>
  </div>

  <div v-if="!scope.currentVersion" class="card">
    <EmptyState title="该项目还没有版本" desc="先在项目管理中创建版本，再回到这里处理工单">
      <button
        v-if="auth.canManageProjects"
        type="button"
        class="btn btn-primary btn-sm"
        @click="router.push('/projects')"
      >
        去项目管理
      </button>
    </EmptyState>
  </div>

  <template v-else>
    <div class="page-head">
      <div>
        <h1 class="page-title">工单管理</h1>
        <p class="page-desc">
          {{ scope.currentProject?.name }} · {{ scope.currentVersion.name }}　{{ scope.currentVersion.description }}
        </p>
      </div>
      <div class="page-head-actions">
        <span class="result-meta">当前范围 {{ total }} 条</span>
        <button v-if="canCreate" type="button" class="btn btn-primary" @click="createVisible = true">
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
            <path d="M12 5v14M5 12h14" />
          </svg>
          新建工单
        </button>
      </div>
    </div>

    <div class="filterbar">
      <label class="f-lite">状态</label>
      <el-select v-model="filters.status" class="compact" style="width: 122px" placeholder="全部状态" clearable @change="applyFilters">
        <el-option v-for="item in STATUS_ORDER" :key="item" :value="item" :label="STATUS_META[item].label" />
      </el-select>

      <label class="f-lite">优先级</label>
      <el-select v-model="filters.priority" class="compact" style="width: 122px" placeholder="全部优先级" clearable @change="applyFilters">
        <el-option v-for="item in PRIORITY_ORDER" :key="item" :value="item" :label="PRIORITY_META[item].label" />
      </el-select>

      <span style="width: 6px"></span>

      <div class="tabs" role="tablist">
        <button
          v-for="tab in quickTabs"
          :key="tab.key"
          type="button"
          class="tab"
          :class="{ active: filters.quick === tab.key }"
          role="tab"
          @click="filters.quick = tab.key; applyFilters()"
        >
          {{ tab.label }}<span class="cnt">{{ counts[tab.key] }}</span>
        </button>
      </div>

      <span class="spacer"></span>

      <el-input
        v-model="filters.keyword"
        class="compact"
        style="width: 200px"
        placeholder="搜索标题关键词"
        clearable
        @keyup.enter="applyFilters"
        @clear="applyFilters"
      >
        <template #prefix>
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color: var(--dim)">
            <circle cx="11" cy="11" r="7" /><path d="M20 20l-3.6-3.6" />
          </svg>
        </template>
      </el-input>

      <button v-if="hasFilter" type="button" class="btn btn-subtle btn-sm" @click="clearFilters">清除筛选</button>
    </div>

    <div class="card" style="overflow: hidden">
      <div v-loading="loading" class="table-wrap">
        <table class="tbl">
          <colgroup>
            <col style="width: 17%" /><col style="width: 29%" /><col style="width: 9%" /><col style="width: 8%" />
            <col style="width: 9%" /><col style="width: 9%" /><col style="width: 13%" /><col style="width: 6%" />
          </colgroup>
          <thead>
            <tr>
              <th>编号</th><th>标题</th><th>状态</th><th>优先级</th><th>创建人</th><th>指派人</th><th>创建时间</th>
              <th style="text-align: center">收藏</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id" class="clickable" @click="openIssue(row)">
              <td><span class="mono">{{ row.issueNo }}</span></td>
              <td>
                <div class="cell-main">
                  <b>{{ row.title }}</b>
                  <span>{{ row.category || '待分类' }}</span>
                </div>
              </td>
              <td><StatusPill :status="row.status" /></td>
              <td><PriorityTag :priority="row.priority" /></td>
              <td>{{ row.creatorName }}</td>
              <td><span v-if="!row.assigneeName" class="muted">未指派</span><span v-else>{{ row.assigneeName }}</span></td>
              <td><span class="mono">{{ formatDateTime(row.createdAt) }}</span></td>
              <td style="text-align: center">
                <StarButton :active="row.favorite" @toggle="toggleFavorite(row)" />
              </td>
            </tr>
            <tr v-if="!rows.length && !loading">
              <td colspan="8">
                <EmptyState title="当前筛选条件下没有工单" desc="调整状态或优先级筛选，或者切换项目版本查看" />
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="total > 0" class="pager">
        <div class="pager-info">共 {{ total }} 条 · 每页 {{ size }} 条 · 第 {{ page }} / {{ pages }} 页</div>
        <div class="pager-btns">
          <button type="button" class="pg" :disabled="page <= 1" aria-label="上一页" @click="goPage(page - 1)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M15 6l-6 6 6 6" /></svg>
          </button>
          <button
            v-for="item in pageItems"
            :key="item"
            type="button"
            class="pg"
            :class="{ active: item === page }"
            @click="goPage(item)"
          >{{ item }}</button>
          <button type="button" class="pg" :disabled="page >= pages" aria-label="下一页" @click="goPage(page + 1)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M9 6l6 6-6 6" /></svg>
          </button>
        </div>
      </div>
    </div>

    <button v-if="canCreate" type="button" class="fab" @click="createVisible = true">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4"><path d="M12 5v14M5 12h14" /></svg>
      新建工单
    </button>
  </template>

  <IssueCreateDialog v-model="createVisible" @created="onCreated" />
</template>
