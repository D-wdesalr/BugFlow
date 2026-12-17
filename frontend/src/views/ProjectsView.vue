<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createProject, listProjects } from '@/api/project'
import { userOptions } from '@/api/user'
import { formatDate } from '@/utils/format'
import EmptyState from '@/components/EmptyState.vue'
import PagerBar from '@/components/PagerBar.vue'

const router = useRouter()

const keyword = ref('')
const page = ref(1)
const size = 20
const rows = ref([])
const total = ref(0)
const pages = ref(1)
const loading = ref(false)

const createVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const pmOptions = ref([])
const form = reactive({ name: '', description: '', pmUserId: null })

const rules = {
  name: [
    { required: true, message: '请填写项目名称', trigger: 'blur' },
    { max: 32, message: '项目名称不能超过 32 个字符', trigger: 'blur' },
  ],
  description: [{ max: 200, message: '项目描述不能超过 200 个字符', trigger: 'blur' }],
  pmUserId: [{ required: true, message: '请选择项目经理', trigger: 'change' }],
}

async function load() {
  loading.value = true
  try {
    const data = await listProjects({
      page: page.value,
      size,
      keyword: keyword.value.trim() || undefined,
    })
    rows.value = data.records || []
    total.value = data.total || 0
    pages.value = Math.max(1, data.pages || 1)
  } catch (error) {
    rows.value = []
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function goPage(target) {
  page.value = target
  load()
}

async function openCreate() {
  form.name = ''
  form.description = ''
  form.pmUserId = null
  formRef.value?.clearValidate()
  createVisible.value = true
  try {
    const users = await userOptions()
    pmOptions.value = users.filter((item) =>
      (item.roles || []).some((role) => role.role === 'PM' || role.role === 'ADMIN'),
    )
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
    const created = await createProject({
      name: form.name.trim(),
      description: form.description.trim() || null,
      pmUserId: form.pmUserId,
    })
    ElMessage.success(`项目「${created.name}」已创建`)
    createVisible.value = false
    page.value = 1
    load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}

function openProject(row) {
  router.push(`/projects/${row.id}`)
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h1 class="page-title">项目管理</h1>
      <p class="page-desc">维护项目与其下的版本，版本可导入全局团队模板；从版本直接进入工单管理。</p>
    </div>
    <div class="page-head-actions">
      <el-input
        v-model="keyword"
        class="compact"
        style="width: 210px"
        placeholder="按项目名称搜索"
        clearable
        @keyup.enter="search"
        @clear="search"
      >
        <template #prefix>
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="color: var(--dim)">
            <circle cx="11" cy="11" r="7" /><path d="M20 20l-3.6-3.6" />
          </svg>
        </template>
      </el-input>
      <button type="button" class="btn btn-primary" @click="openCreate">
        <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
          <path d="M12 5v14M5 12h14" />
        </svg>
        新建项目
      </button>
    </div>
  </div>

  <div class="card" style="overflow: hidden">
    <div v-loading="loading" class="table-wrap">
      <table class="tbl">
        <colgroup>
          <col style="width: 26%" /><col style="width: 30%" /><col style="width: 12%" /><col style="width: 10%" />
          <col style="width: 14%" /><col style="width: 8%" />
        </colgroup>
        <thead>
          <tr><th>项目名称</th><th>项目描述</th><th>项目经理</th><th>版本数量</th><th>创建时间</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id" class="clickable" @click="openProject(row)">
            <td>
              <div class="cell-main">
                <b>{{ row.name }}</b>
                <span class="mono">P{{ row.id }} · {{ row.issueCount }} 条工单</span>
              </div>
            </td>
            <td><span class="ellip">{{ row.description || '—' }}</span></td>
            <td>{{ row.pmName }}</td>
            <td class="tnum">{{ row.versionCount }}</td>
            <td><span class="mono">{{ formatDate(row.createdAt) }}</span></td>
            <td><button type="button" class="btn btn-ghost btn-sm" @click.stop="openProject(row)">进入</button></td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="6">
              <EmptyState title="没有匹配的项目" desc="换个关键词，或清空搜索查看全部项目" />
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <PagerBar :page="page" :pages="pages" :total="total" :size="size" @change="goPage" />
  </div>

  <p style="font-size: 11px; color: var(--dim); margin-top: 10px">
    仅项目经理与管理员可新建项目与版本。点击行或“进入”查看项目详情。
  </p>

  <el-dialog v-model="createVisible" title="新建项目" width="520px" :close-on-click-modal="false">
    <div class="modal-sub" style="margin-bottom: 12px">创建后可在项目详情中添加版本</div>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="项目名称" prop="name">
        <el-input v-model="form.name" maxlength="32" placeholder="例如：会员权益中心" />
      </el-form-item>
      <el-form-item label="项目描述" prop="description">
        <el-input v-model="form.description" type="textarea" :rows="3" maxlength="200" placeholder="一句话说明项目范围" />
      </el-form-item>
      <el-form-item label="项目经理" prop="pmUserId" style="margin-bottom: 4px">
        <el-select v-model="form.pmUserId" placeholder="从具有项目经理角色的用户中选择">
          <el-option
            v-for="item in pmOptions"
            :key="item.id"
            :value="item.id"
            :label="`${item.name} · ${item.username}`"
          />
        </el-select>
      </el-form-item>
      <p class="dialog-tip">只有在该用户已加入某个团队并拥有「项目经理」或「管理员」角色时才可被选为项目经理。</p>
    </el-form>
    <template #footer>
      <button type="button" class="btn btn-ghost" @click="createVisible = false">取消</button>
      <button type="button" class="btn btn-primary" :disabled="submitting" @click="submitCreate">
        {{ submitting ? '创建中…' : '创建项目' }}
      </button>
    </template>
  </el-dialog>
</template>
