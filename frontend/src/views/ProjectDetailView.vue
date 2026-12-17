<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createVersion, getProject } from '@/api/project'
import { listTeams } from '@/api/team'
import { useScopeStore } from '@/stores/scope'
import { formatDate } from '@/utils/format'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const scope = useScopeStore()

const project = ref(null)
const versions = ref([])
const loading = ref(false)
const errorText = ref('')

const createVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const teamOptions = ref([])
const form = reactive({ name: '', description: '', teamId: null })

const rules = {
  name: [
    { required: true, message: '请填写版本号', trigger: 'blur' },
    { pattern: /^v?\d+(\.\d+){0,2}$/i, message: '版本号格式应为 v1.0 / v2.0 这类形式', trigger: 'blur' },
  ],
  description: [{ max: 200, message: '版本描述不能超过 200 个字符', trigger: 'blur' }],
}

const projectId = computed(() => route.params.id)

async function load() {
  loading.value = true
  errorText.value = ''
  try {
    const data = await getProject(projectId.value)
    project.value = data.project
    versions.value = data.versions || []
  } catch (error) {
    project.value = null
    versions.value = []
    errorText.value = error.message
  } finally {
    loading.value = false
  }
}

async function openCreate() {
  form.name = ''
  form.description = ''
  form.teamId = null
  formRef.value?.clearValidate()
  createVisible.value = true
  try {
    const data = await listTeams({ page: 1, size: 100 })
    teamOptions.value = data.records || []
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function submitCreate() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const created = await createVersion(projectId.value, {
      name: form.name.trim(),
      description: form.description.trim() || null,
      teamId: form.teamId || null,
    })
    ElMessage.success(`版本 ${created.name} 已创建`)
    createVisible.value = false
    await load()
    if (scope.projectId === created.projectId) {
      await scope.loadVersions(created.projectId)
    }
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}

async function openVersionIssues(version) {
  try {
    await scope.switchScope(project.value.project.id, version.id)
    router.push('/issues')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <button type="button" class="back-link" @click="router.push('/projects')">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M15 6l-6 6 6 6" /></svg>
      返回项目列表
    </button>

    <div v-if="errorText" class="card">
      <EmptyState title="无法打开该项目" :desc="errorText">
        <button type="button" class="btn btn-ghost btn-sm" @click="router.push('/projects')">返回项目列表</button>
      </EmptyState>
    </div>

    <template v-if="project">
      <div class="info-card">
        <div class="info-main">
          <div class="info-name">
            {{ project.name }}<span class="info-id">P{{ project.id }}</span>
          </div>
          <div class="info-desc">{{ project.description || '—' }}</div>
          <div class="info-meta">
            <div class="kv">项目经理<b>{{ project.pmName }}</b></div>
            <div class="kv">版本数量<b>{{ versions.length }}</b></div>
            <div class="kv">工单总数<b>{{ project.issueCount }}</b></div>
            <div class="kv">创建时间<b>{{ formatDate(project.createdAt) }}</b></div>
          </div>
        </div>
        <button type="button" class="btn btn-primary" @click="openCreate">
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
            <path d="M12 5v14M5 12h14" />
          </svg>
          新建版本
        </button>
      </div>

      <div class="card" style="overflow: hidden">
        <div class="card-head">
          <span class="card-title">版本列表</span><span class="card-sub">按创建时间倒序</span>
        </div>
        <div class="table-wrap">
          <table class="tbl">
            <colgroup>
              <col style="width: 14%" /><col style="width: 34%" /><col style="width: 16%" />
              <col style="width: 14%" /><col style="width: 12%" /><col style="width: 10%" />
            </colgroup>
            <thead>
              <tr><th>版本号</th><th>版本描述</th><th>创建时间</th><th>团队名称</th><th>工单数量</th><th>操作</th></tr>
            </thead>
            <tbody>
              <tr v-for="item in versions" :key="item.id" class="clickable" @click="openVersionIssues(item)">
                <td><span class="mono" style="color: var(--text); font-size: 12.5px">{{ item.name }}</span></td>
                <td><span class="ellip">{{ item.description || '—' }}</span></td>
                <td><span class="mono">{{ formatDate(item.createdAt) }}</span></td>
                <td>
                  <span v-if="item.teamName">{{ item.teamName }}</span>
                  <span v-else class="muted">空团队</span>
                </td>
                <td class="tnum">{{ item.issueCount }}</td>
                <td>
                  <button type="button" class="btn btn-ghost btn-sm" @click.stop="openVersionIssues(item)">工单管理</button>
                </td>
              </tr>
              <tr v-if="!versions.length">
                <td colspan="6">
                  <EmptyState title="该项目还没有版本" desc="点击右上角“新建版本”创建第一个版本，并可导入团队模板" />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>

    <el-dialog v-model="createVisible" title="新建版本" width="520px" :close-on-click-modal="false">
      <div class="modal-sub" style="margin-bottom: 12px">所属项目：{{ project?.name }}</div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="版本号" prop="name">
          <el-input v-model="form.name" placeholder="建议格式：v2.6" />
        </el-form-item>
        <el-form-item label="版本描述" prop="description">
          <el-input v-model="form.description" maxlength="200" placeholder="例如：支付链路灰度与对账补偿" />
        </el-form-item>
        <el-form-item label="导入团队" style="margin-bottom: 4px">
          <el-select v-model="form.teamId" clearable placeholder="不导入（空团队）">
            <el-option
              v-for="item in teamOptions"
              :key="item.id"
              :value="item.id"
              :label="`${item.name} · ${item.memberCount} 人`"
            />
          </el-select>
          <p class="dialog-tip">导入后该版本按团队当前成员角色鉴权；之后团队成员变更会立即生效。</p>
        </el-form-item>
      </el-form>
      <template #footer>
        <button type="button" class="btn btn-ghost" @click="createVisible = false">取消</button>
        <button type="button" class="btn btn-primary" :disabled="submitting" @click="submitCreate">
          {{ submitting ? '创建中…' : '创建版本' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>
