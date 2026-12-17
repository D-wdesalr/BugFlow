<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createUser,
  listUsers,
  resetPassword,
  updateUser,
  updateUserStatus,
} from '@/api/user'
import { formatDate } from '@/utils/format'
import EmptyState from '@/components/EmptyState.vue'
import PagerBar from '@/components/PagerBar.vue'

const keyword = ref('')
const page = ref(1)
const size = 20
const rows = ref([])
const total = ref(0)
const pages = ref(1)
const loading = ref(false)

const createVisible = ref(false)
const createRef = ref(null)
const createForm = reactive({
  username: '',
  name: '',
  email: '',
  phone: '',
  password: '',
})
const createRules = {
  username: [
    { required: true, message: '请填写用户名', trigger: 'blur' },
    { max: 32, message: '用户名不能超过 32 个字符', trigger: 'blur' },
  ],
  name: [
    { required: true, message: '请填写真实姓名', trigger: 'blur' },
    { max: 32, message: '姓名不能超过 32 个字符', trigger: 'blur' },
  ],
  email: [
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' },
    { max: 64, message: '邮箱不能超过 64 个字符', trigger: 'blur' },
  ],
  phone: [{ max: 32, message: '手机号不能超过 32 个字符', trigger: 'blur' }],
  password: [
    { required: true, message: '请设置初始密码', trigger: 'blur' },
    { min: 6, max: 64, message: '初始密码长度需为 6-64 位', trigger: 'blur' },
  ],
}

const editVisible = ref(false)
const editRef = ref(null)
const editingId = ref(null)
const editForm = reactive({ name: '', email: '', phone: '', username: '' })
const editRules = {
  name: [
    { required: true, message: '请填写真实姓名', trigger: 'blur' },
    { max: 32, message: '姓名不能超过 32 个字符', trigger: 'blur' },
  ],
  email: [
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' },
    { max: 64, message: '邮箱不能超过 64 个字符', trigger: 'blur' },
  ],
  phone: [{ max: 32, message: '手机号不能超过 32 个字符', trigger: 'blur' }],
}

const resetVisible = ref(false)
const resetRef = ref(null)
const resettingUser = ref(null)
const resetForm = reactive({ password: '' })
const resetRules = {
  password: [
    { required: true, message: '请填写新密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度需为 6-64 位', trigger: 'blur' },
  ],
}

const submitting = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await listUsers({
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

function roleText(user) {
  const list = user.roles || []
  return list.length ? list.map((item) => `${item.teamName}·${item.roleLabel}`).join('、') : '未加入团队'
}

function openCreate() {
  Object.assign(createForm, { username: '', name: '', email: '', phone: '', password: '' })
  createRef.value?.clearValidate()
  createVisible.value = true
}

async function submitCreate() {
  try {
    await createRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const created = await createUser({
      username: createForm.username.trim(),
      name: createForm.name.trim(),
      email: createForm.email.trim() || null,
      phone: createForm.phone.trim() || null,
      password: createForm.password,
    })
    ElMessage.success(`用户「${created.name}」已创建，请在团队管理中添加成员并分配角色`)
    createVisible.value = false
    page.value = 1
    load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}

function openEdit(user) {
  editingId.value = user.id
  Object.assign(editForm, {
    username: user.username,
    name: user.name,
    email: user.email || '',
    phone: user.phone || '',
  })
  editRef.value?.clearValidate()
  editVisible.value = true
}

async function submitEdit() {
  try {
    await editRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    await updateUser(editingId.value, {
      name: editForm.name.trim(),
      email: editForm.email.trim() || null,
      phone: editForm.phone.trim() || null,
    })
    ElMessage.success('用户信息已保存')
    editVisible.value = false
    load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}

function openReset(user) {
  resettingUser.value = user
  resetForm.password = ''
  resetRef.value?.clearValidate()
  resetVisible.value = true
}

async function submitReset() {
  try {
    await resetRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    await resetPassword(resettingUser.value.id, resetForm.password)
    ElMessage.success(`已重置「${resettingUser.value.name}」的密码`)
    resetVisible.value = false
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(user) {
  if (user.active) {
    try {
      await ElMessageBox.confirm(
        `禁用 ${user.name}（${user.username}）后该用户将无法登录系统，已创建的工单与日志保留。`,
        '禁用该用户？',
        { confirmButtonText: '禁用用户', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    const updated = await updateUserStatus(user.id, !user.active)
    const index = rows.value.findIndex((item) => item.id === user.id)
    if (index >= 0) rows.value[index] = updated
    ElMessage.success(updated.active ? `已启用 ${updated.name}` : `已禁用 ${updated.name}`)
  } catch (error) {
    ElMessage.error(error.message)
  }
}

onMounted(load)
</script>

<template>
  <div class="page-head">
    <div>
      <h1 class="page-title">用户管理</h1>
      <p class="page-desc">仅管理员可见。禁用用户后无法登录，但历史工单与操作日志保留；用户角色来自所在的团队。</p>
    </div>
    <div class="page-head-actions">
      <el-input
        v-model="keyword"
        class="compact"
        style="width: 210px"
        placeholder="搜索用户名或姓名"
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
        新建用户
      </button>
    </div>
  </div>

  <div class="card" style="overflow: hidden">
    <div v-loading="loading" class="table-wrap">
      <table class="tbl" style="min-width: 980px">
        <colgroup>
          <col style="width: 13%" /><col style="width: 18%" /><col style="width: 20%" /><col style="width: 13%" />
          <col style="width: 9%" /><col style="width: 12%" /><col style="width: 15%" />
        </colgroup>
        <thead>
          <tr><th>用户名</th><th>真实姓名 / 团队角色</th><th>邮箱</th><th>手机号</th><th>状态</th><th>创建时间</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td><span class="mono" style="color: var(--text); font-size: 12px">{{ row.username }}</span></td>
            <td>
              <div class="cell-main">
                <b>{{ row.name }}</b>
                <span :title="roleText(row)">{{ roleText(row) }}</span>
              </div>
            </td>
            <td><span class="ellip">{{ row.email || '—' }}</span></td>
            <td><span class="mono">{{ row.phone || '—' }}</span></td>
            <td>
              <span class="status-dot" :class="{ off: !row.active }"><i></i>{{ row.active ? '启用' : '禁用' }}</span>
            </td>
            <td><span class="mono">{{ formatDate(row.createdAt) }}</span></td>
            <td style="white-space: nowrap">
              <button type="button" class="btn btn-subtle btn-sm" @click="openEdit(row)">编辑</button>
              <button type="button" class="btn btn-subtle btn-sm" @click="openReset(row)">重置密码</button>
              <button
                type="button"
                class="btn btn-sm"
                :class="row.active ? 'btn-danger-ghost' : 'btn-ghost'"
                @click="toggleStatus(row)"
              >{{ row.active ? '禁用' : '启用' }}</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="7"><EmptyState title="没有匹配的用户" desc="调整关键词，或新建用户并加入团队" /></td>
          </tr>
        </tbody>
      </table>
    </div>
    <PagerBar :page="page" :pages="pages" :total="total" :size="size" unit="名" @change="goPage" />
  </div>

  <el-dialog v-model="createVisible" title="新建用户" width="560px" :close-on-click-modal="false">
    <div class="modal-sub" style="margin-bottom: 12px">账号由管理员创建，系统不提供注册入口</div>
    <el-form ref="createRef" :model="createForm" :rules="createRules" label-position="top">
      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 14px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="createForm.username" maxlength="32" placeholder="登录账号" />
        </el-form-item>
        <el-form-item label="真实姓名" prop="name">
          <el-input v-model="createForm.name" maxlength="32" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="createForm.email" maxlength="64" placeholder="name@bugflow.cn" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="createForm.phone" maxlength="32" placeholder="可选" />
        </el-form-item>
      </div>
      <el-form-item label="初始密码" prop="password">
        <el-input v-model="createForm.password" type="password" show-password maxlength="64" placeholder="至少 6 位" />
      </el-form-item>
      <p class="dialog-tip" style="margin-bottom: 4px">
        新建用户不分配固定角色，需要到「团队管理 → 添加成员」时选择团队角色。
      </p>
    </el-form>
    <template #footer>
      <button type="button" class="btn btn-ghost" @click="createVisible = false">取消</button>
      <button type="button" class="btn btn-primary" :disabled="submitting" @click="submitCreate">
        {{ submitting ? '创建中…' : '创建用户' }}
      </button>
    </template>
  </el-dialog>

  <el-dialog v-model="editVisible" title="编辑用户" width="520px" :close-on-click-modal="false">
    <div class="modal-sub" style="margin-bottom: 12px">用户名创建后不可修改，编辑不涉及密码</div>
    <el-form ref="editRef" :model="editForm" :rules="editRules" label-position="top">
      <el-form-item label="用户名">
        <el-input :model-value="editForm.username" disabled />
      </el-form-item>
      <el-form-item label="真实姓名" prop="name">
        <el-input v-model="editForm.name" maxlength="32" />
      </el-form-item>
      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 14px">
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="editForm.email" maxlength="64" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="editForm.phone" maxlength="32" />
        </el-form-item>
      </div>
    </el-form>
    <template #footer>
      <button type="button" class="btn btn-ghost" @click="editVisible = false">取消</button>
      <button type="button" class="btn btn-primary" :disabled="submitting" @click="submitEdit">
        {{ submitting ? '保存中…' : '保存修改' }}
      </button>
    </template>
  </el-dialog>

  <el-dialog v-model="resetVisible" title="重置密码" width="460px" :close-on-click-modal="false">
    <div class="modal-sub" style="margin-bottom: 12px">
      {{ resettingUser?.name }} · {{ resettingUser?.username }}
    </div>
    <el-form ref="resetRef" :model="resetForm" :rules="resetRules" label-position="top">
      <el-form-item label="新密码" prop="password" style="margin-bottom: 4px">
        <el-input v-model="resetForm.password" type="password" show-password maxlength="64" placeholder="至少 6 位" />
      </el-form-item>
    </el-form>
    <template #footer>
      <button type="button" class="btn btn-ghost" @click="resetVisible = false">取消</button>
      <button type="button" class="btn btn-primary" :disabled="submitting" @click="submitReset">
        {{ submitting ? '重置中…' : '确认重置' }}
      </button>
    </template>
  </el-dialog>
</template>
