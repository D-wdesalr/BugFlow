<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { dashboardCharts, dashboardSummary } from '@/api/dashboard'
import { useAuthStore } from '@/stores/auth'
import { useScopeStore } from '@/stores/scope'
import { todayText } from '@/utils/format'
import EmptyState from '@/components/EmptyState.vue'

const auth = useAuthStore()
const scope = useScopeStore()

const loading = ref(false)
const summary = ref({ total: 0, pending: 0, todayNew: 0, mineOpen: 0 })
const charts = ref({
  statusDistribution: [],
  versionCounts: [],
  trend7d: [],
  personalCompletion: { done: 0, total: 0, rate: 0 },
})

const statusEl = ref(null)
const versionsEl = ref(null)
const trendEl = ref(null)
const mineEl = ref(null)
const instances = {}
let requestToken = 0

const projectOptions = computed(() => scope.projects)
const versionOptions = computed(() => scope.versions)
const completionRate = computed(() => charts.value.personalCompletion?.rate || 0)
const pendingPercent = computed(() =>
  summary.value.total ? Math.round((summary.value.pending / summary.value.total) * 100) : 0,
)

function initChart(key, el) {
  if (!el) return null
  if (!instances[key]) {
    instances[key] = echarts.init(el)
  }
  return instances[key]
}

function baseOption() {
  return {
    textStyle: {
      fontFamily: '"Segoe UI","PingFang SC","Microsoft YaHei",sans-serif',
      fontSize: 11,
      color: '#5f6d80',
    },
    tooltip: {
      confine: true,
      backgroundColor: '#101a27',
      borderWidth: 0,
      textStyle: { color: '#e9f0f9', fontSize: 11 },
    },
    animationDuration: 220,
  }
}

function renderCharts() {
  if (!scope.versionId) {
    Object.values(instances).forEach((item) => item.dispose())
    Object.keys(instances).forEach((key) => delete instances[key])
    return
  }

  const c1 = initChart('status', statusEl.value)
  if (c1) {
    const data = (charts.value.statusDistribution || []).map((item) => ({
      name: `${item.statusLabel} ${item.count}`,
      value: item.count,
    }))
    c1.setOption({
      ...baseOption(),
      color: ['#5b6b82', '#2a4fd7', '#6a4fc0', '#137f57'],
      tooltip: { ...baseOption().tooltip, formatter: '{b}（{d}%）' },
      legend: {
        bottom: 2,
        left: 'center',
        icon: 'circle',
        itemWidth: 7,
        itemHeight: 7,
        itemGap: 13,
        textStyle: { fontSize: 10.5, color: '#5f6d80' },
      },
      series: [
        {
          type: 'pie',
          radius: ['0%', '64%'],
          center: ['50%', '45%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#fff', borderWidth: 2 },
          label: { fontSize: 11, color: '#3b4757', formatter: '{b}' },
          labelLine: { length: 7, length2: 5 },
          data: data.some((item) => item.value > 0)
            ? data
            : [{ name: '暂无数据', value: 1, itemStyle: { color: '#e6eaf1' }, label: { show: true, formatter: '暂无数据' } }],
        },
      ],
    })
  }

  const c2 = initChart('versions', versionsEl.value)
  if (c2) {
    const data = charts.value.versionCounts || []
    c2.setOption({
      ...baseOption(),
      grid: { left: 38, right: 16, top: 16, bottom: 28 },
      tooltip: {
        ...baseOption().tooltip,
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: (params) => `${params[0].name}：${params[0].value} 条`,
      },
      xAxis: {
        type: 'category',
        data: data.map((item) => item.name),
        axisLine: { lineStyle: { color: '#e6eaf1' } },
        axisTick: { show: false },
        axisLabel: { color: '#5f6d80', fontSize: 11, margin: 10 },
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        splitLine: { lineStyle: { color: '#eef1f6' } },
        axisLine: { show: false },
        axisLabel: { color: '#8b97a8', fontSize: 10 },
      },
      series: [
        {
          type: 'bar',
          barWidth: '38%',
          data: data.map((item) => ({
            value: item.count,
            itemStyle: { color: item.current ? '#2a4fd7' : '#b3bfd0' },
          })),
          itemStyle: { borderRadius: [2, 2, 0, 0] },
        },
      ],
    })
  }

  const c3 = initChart('trend', trendEl.value)
  if (c3) {
    const data = charts.value.trend7d || []
    c3.setOption({
      ...baseOption(),
      grid: { left: 34, right: 18, top: 18, bottom: 28 },
      tooltip: {
        ...baseOption().tooltip,
        trigger: 'axis',
        axisPointer: { type: 'line', lineStyle: { color: '#c5cedb' }, snap: false },
        formatter: (params) => `${params[0].axisValue}：${params[0].value} 条`,
      },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: data.map((item) => item.label),
        axisLine: { lineStyle: { color: '#dde3ec' } },
        axisTick: { show: false },
        axisLabel: { color: '#8b97a8', fontSize: 10 },
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        splitLine: { lineStyle: { color: '#eef1f6' } },
        axisLine: { show: false },
        axisLabel: { color: '#8b97a8', fontSize: 10 },
      },
      series: [
        {
          type: 'line',
          data: data.map((item) => item.count),
          symbol: 'circle',
          symbolSize: 5,
          lineStyle: { width: 2, color: '#2a4fd7' },
          itemStyle: { color: '#2a4fd7', borderColor: '#fff', borderWidth: 1 },
          emphasis: { scale: 1.3 },
        },
      ],
    })
  }

  const c4 = initChart('mine', mineEl.value)
  if (c4) {
    const completion = charts.value.personalCompletion || { done: 0, total: 0 }
    c4.setOption({
      ...baseOption(),
      color: ['#137f57', '#e6eaf1'],
      tooltip: { ...baseOption().tooltip, formatter: '{b}：{c} 条' },
      legend: {
        bottom: 2,
        left: 'center',
        icon: 'circle',
        itemWidth: 7,
        itemHeight: 7,
        itemGap: 13,
        textStyle: { fontSize: 10.5, color: '#5f6d80' },
      },
      series: [
        {
          type: 'pie',
          radius: ['44%', '66%'],
          center: ['50%', '45%'],
          itemStyle: { borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          labelLine: { show: false },
          data: completion.total
            ? [
                { name: '已完成', value: completion.done },
                { name: '未完成', value: Math.max(completion.total - completion.done, 0) },
              ]
            : [{ name: '暂无指派', value: 1, itemStyle: { color: '#e6eaf1' } }],
        },
      ],
    })
  }
}

async function loadAll() {
  if (!scope.projectId || !scope.versionId) {
    summary.value = { total: 0, pending: 0, todayNew: 0, mineOpen: 0 }
    charts.value = {
      statusDistribution: [],
      versionCounts: [],
      trend7d: [],
      personalCompletion: { done: 0, total: 0, rate: 0 },
    }
    return
  }

  const token = ++requestToken
  loading.value = true
  try {
    const [summaryData, chartsData] = await Promise.all([
      dashboardSummary({ projectId: scope.projectId, versionId: scope.versionId }),
      dashboardCharts({ projectId: scope.projectId, versionId: scope.versionId }),
    ])
    if (token !== requestToken) return
    summary.value = summaryData
    charts.value = chartsData
    await nextTick()
    renderCharts()
  } catch (error) {
    if (token === requestToken) {
      ElMessage.error(error.message)
    }
  } finally {
    if (token === requestToken) loading.value = false
  }
}

async function changeProject(projectId) {
  try {
    await scope.selectProject(projectId)
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function changeVersion(versionId) {
  try {
    await scope.switchScope(scope.projectId, versionId)
  } catch (error) {
    ElMessage.error(error.message)
  }
}

function resizeAll() {
  Object.values(instances).forEach((item) => {
    try {
      item.resize()
    } catch {
      /* ignore */
    }
  })
}

onMounted(async () => {
  await loadAll()
  window.addEventListener('resize', resizeAll)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeAll)
  Object.values(instances).forEach((item) => item.dispose())
})

watch(() => [scope.projectId, scope.versionId], loadAll)
</script>

<template>
  <div class="page-head">
    <div>
      <h1 class="page-title">数据看板</h1>
      <p class="page-desc">按项目与版本统计工单分布、版本对比与近 7 天趋势，数据随选择同步刷新。</p>
    </div>
  </div>

  <div class="card" v-if="!scope.currentVersion">
    <EmptyState title="该项目还没有版本" desc="创建版本后即可查看看板统计" />
  </div>

  <template v-else>
    <div class="scope-row">
      <el-select v-model="scope.projectId" class="compact" style="width: 190px" @change="changeProject">
        <el-option v-for="item in projectOptions" :key="item.id" :value="item.id" :label="item.name" />
      </el-select>
      <el-select v-model="scope.versionId" class="compact" style="width: 220px" @change="changeVersion">
        <el-option
          v-for="item in versionOptions"
          :key="item.id"
          :value="item.id"
          :label="`${item.name} · ${item.description || '暂无描述'}`"
        />
      </el-select>
      <span class="hint">
        当前统计范围：{{ scope.currentProject?.name }} / {{ scope.currentVersion.name }}
      </span>
    </div>

    <div v-loading="loading" class="stat-grid">
      <div class="stat accent-slate">
        <div class="k">
          工单总数
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
            <rect x="3" y="3" width="18" height="18" rx="4" /><path d="M8 8h8M8 12h8M8 16h5" />
          </svg>
        </div>
        <div class="v">{{ summary.total }}<small>条</small></div>
        <div class="foot"><span class="tag">{{ scope.currentVersion.name }}</span>当前版本全部工单</div>
      </div>

      <div class="stat accent-primary">
        <div class="k">
          待处理
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
            <circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" />
          </svg>
        </div>
        <div class="v">{{ summary.pending }}<small>条</small></div>
        <div class="foot"><span class="tag">新建 + 处理中</span>占总数 {{ pendingPercent }}%</div>
      </div>

      <div class="stat accent-warn">
        <div class="k">
          今日新增
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
            <path d="M12 5v14M5 12h14" />
          </svg>
        </div>
        <div class="v">{{ summary.todayNew }}<small>条</small></div>
        <div class="foot"><span class="tag">{{ todayText() }}</span>当天创建的工单</div>
      </div>

      <div class="stat accent-ok">
        <div class="k">
          我的待办
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
            <circle cx="9" cy="8" r="3" /><path d="M3 19c0-3 2.7-5 6-5s6 2 6 5" /><path d="M16 8h5M16 12h5" />
          </svg>
        </div>
        <div class="v">{{ summary.mineOpen }}<small>条</small></div>
        <div class="foot"><span class="tag">{{ auth.user?.name }}</span>指派给我且未关闭</div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="chart-card">
        <div class="chart-head">
          <div>
            <div class="chart-title">工单状态分布</div>
            <div class="chart-note">{{ scope.currentVersion.name }} · 当前版本 {{ summary.total }} 条</div>
          </div>
        </div>
        <div ref="statusEl" class="chart"></div>
      </div>

      <div class="chart-card">
        <div class="chart-head">
          <div>
            <div class="chart-title">各版本工单数量</div>
            <div class="chart-note">{{ scope.currentProject?.name }} · 共 {{ versionOptions.length }} 个版本</div>
          </div>
        </div>
        <div ref="versionsEl" class="chart"></div>
      </div>

      <div class="chart-card">
        <div class="chart-head">
          <div>
            <div class="chart-title">近 7 天工单趋势</div>
            <div class="chart-note">按创建时间统计当前版本</div>
          </div>
        </div>
        <div ref="trendEl" class="chart"></div>
      </div>

      <div class="chart-card">
        <div class="chart-head">
          <div>
            <div class="chart-title">个人工单完成率</div>
            <div class="chart-note">{{ auth.user?.name }} · {{ scope.currentProject?.name }} 全部版本</div>
          </div>
        </div>
        <div class="ring-wrap">
          <div ref="mineEl" class="chart"></div>
          <div class="ring-center">
            <span class="ring-pct">{{ completionRate }}%</span>
            <span class="ring-label">完成率</span>
          </div>
        </div>
      </div>
    </div>
  </template>
</template>
