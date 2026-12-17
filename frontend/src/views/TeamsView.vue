<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createTeam, listTeams } from '@/api/team'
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
const form = reactive({ name: '', description: '' })

const rules = {
  name: [
    { required: true, message: '请填写团队名称', trigger: 'blur' },
    { max: 32, message: '团队名称不能超过 32 个字符', trigger: 'blur' },
  ],
  description: [{ max: 200, message: '团队描述不能超过 200 个字符', trigger: 'blur' }],
}

async function load() {
  loading.value = true
  try {
    const data = await listTeams({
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

function openCreate() {
  form.name = ''
  form.description = ''
  formRef.value?.clearValidate()
  createVisible.value = true
}

async function submitCreate() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const created = await createTeam({
      name: form.name.trim(),
      description: form.description.trim() || null,
    })
    ElMessage.success(`团队「${created.name}」已创建，可添加成员`)
    createVisible.value = false
    page.value = 1
    load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}

function openTeam(row) {
  router.push(`/teams/${row.id}`)
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h1 class="page-title">团队管理</h1>
      <p class="page-desc">全局团队模板：一个用户在同一团队中只有一个角色；新建版本时可直接导入整个团队。</p>
    </div>
    <div class="page-head-actions">
      <el-input
        v-model="keyword"
        class="compact"
        style="width: 210px"
        placeholder="按团队名称搜索"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <button type="button" class="btn btn-primary" @click="openCreate">
        <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
          <path d="M12 5v14M5 12h14" />
        </svg>
        新建团队
      </button>
    </div>
  </div>

  <div class="card" style="overflow: hidden">
    <div v-loading="loading" class="table-wrap">
      <table class="tbl">
        <colgroup>
          <col style="width: 26%" /><col style="width: 36%" /><col style="width: 12%" /><col style="width: 14%" /><col style="width: 12%" />
        </colgroup>
        <thead>
          <tr><th>团队名称</th><th>团队描述</th><th>成员数量</th><th>创建时间</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id" class="clickable" @click="openTeam(row)">
            <td>
              <div class="cell-main">
                <b>{{ row.name }}</b>
                <span class="mono">T{{ row.id }} · {{ row.versionCount }} 个版本</span>
              </div>
            </td>
            <td><span class="ellip">{{ row.description || '—' }}</span></td>
            <td class="tnum">{{ row.memberCount }}</td>
            <td><span class="mono">{{ formatDate(row.createdAt) }}</span></td>
            <td><button type="button" class="btn btn-ghost btn-sm" @click.stop="openTeam(row)">编辑</button></td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="5"><EmptyState title="没有匹配的团队" desc="换个关键词，或新建团队后添加成员" /></td>
          </tr>
        </tbody>
      </table>
    </div>
    <PagerBar :page="page" :pages="pages" :total="total" :size="size" unit="个" @change="goPage" />
  </div>

  <p style="font-size: 11px; color: var(--dim); margin-top: 10px">
    团队成员角色是系统唯一的权限来源：管理员可管理用户与全部项目，项目经理可管理所属项目与团队。
  </p>

  <el-dialog v-model="createVisible" title="新建团队" width="500px" :close-on-click-modal="false">
    <div class="modal-sub" style="margin-bottom: 12px">团队是全局模板，可在新建版本时导入</div>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="团队名称" prop="name">
        <el-input v-model="form.name" maxlength="32" placeholder="例如：会员权益小组" />
      </el-form-item>
      <el-form-item label="团队描述" prop="description" style="margin-bottom: 4px">
        <el-input v-model="form.description" type="textarea" :rows="3" maxlength="200" placeholder="负责的业务范围" />
      </el-form-item>
    </el-form>
    <template #footer>
      <button type="button" class="btn btn-ghost" @click="createVisible = false">取消</button>
      <button type="button" class="btn btn-primary" :disabled="submitting" @click="submitCreate">
        {{ submitting ? '创建中…' : '创建团队' }}
      </button>
    </template>
  </el-dialog>
</template>
