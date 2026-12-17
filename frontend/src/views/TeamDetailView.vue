<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addTeamMembers,
  getTeam,
  removeTeamMember,
  updateTeamMemberRole,
} from '@/api/team'
import { userOptions } from '@/api/user'
import { ROLE_LABELS, ROLE_ORDER } from '@/utils/constants'
import { formatDate } from '@/utils/format'
import EmptyState from '@/components/EmptyState.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const router = useRouter()

const team = ref(null)
const loading = ref(false)
const errorText = ref('')

const addVisible = ref(false)
const addSubmitting = ref(false)
const options = ref([])
const selectedIds = ref([])
const addRole = ref('DEVELOPER')

const teamId = computed(() => route.params.id)
const availableUsers = computed(() => {
  const currentIds = new Set((team.value?.members || []).map((item) => item.userId))
  return options.value.filter((item) => !currentIds.has(item.id))
})

async function load() {
  loading.value = true
  errorText.value = ''
  try {
    team.value = await getTeam(teamId.value)
  } catch (error) {
    team.value = null
    errorText.value = error.message
  } finally {
    loading.value = false
  }
}

async function openAdd() {
  selectedIds.value = []
  addRole.value = 'DEVELOPER'
  addVisible.value = true
  try {
    options.value = await userOptions()
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function submitAdd() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请至少选择一名用户')
    return
  }
  addSubmitting.value = true
  try {
    const data = await addTeamMembers(teamId.value, {
      userIds: selectedIds.value,
      role: addRole.value,
    })
    team.value = data
    addVisible.value = false
    ElMessage.success(`已添加 ${selectedIds.value.length} 名成员，角色：${ROLE_LABELS[addRole.value]}`)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    addSubmitting.value = false
  }
}

async function changeRole(member, role) {
  if (role === member.role) return
  try {
    team.value = await updateTeamMemberRole(teamId.value, member.userId, role)
    ElMessage.success(`已更新 ${member.name} 的角色为 ${ROLE_LABELS[role]}`)
  } catch (error) {
    ElMessage.error(error.message)
    await load()
  }
}

async function removeMember(member) {
  try {
    await ElMessageBox.confirm(
      `移除后 ${member.name}（${member.username}）将不再拥有该团队的任何权限，确定继续？`,
      '移除团队成员',
      { confirmButtonText: '移除成员', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    team.value = await removeTeamMember(teamId.value, member.userId)
    ElMessage.success(`已移除 ${member.name}`)
  } catch (error) {
    ElMessage.error(error.message)
  }
}

const referencedText = computed(() => (team.value?.referencedVersions || []).join('、') || '—')

onMounted(load)
</script>

<template>
  <div v-loading="loading">
    <button type="button" class="back-link" @click="router.push('/teams')">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M15 6l-6 6 6 6" /></svg>
      返回团队列表
    </button>

    <div v-if="errorText" class="card">
      <EmptyState title="无法打开该团队" :desc="errorText">
        <button type="button" class="btn btn-ghost btn-sm" @click="router.push('/teams')">返回团队列表</button>
      </EmptyState>
    </div>

    <template v-if="team">
      <div class="info-card">
        <div class="info-main">
          <div class="info-name">
            {{ team.name }}<span class="info-id">T{{ team.id }}</span>
          </div>
          <div class="info-desc">{{ team.description || '—' }}</div>
          <div class="info-meta">
            <div class="kv">成员数量<b>{{ team.memberCount }}</b></div>
            <div class="kv">创建时间<b>{{ formatDate(team.createdAt) }}</b></div>
            <div class="kv">引用版本<b>{{ referencedText }}</b></div>
          </div>
        </div>
        <button type="button" class="btn btn-primary" @click="openAdd">
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
            <path d="M12 5v14M5 12h14" />
          </svg>
          添加成员
        </button>
      </div>

      <div class="card" style="overflow: hidden">
        <div class="card-head">
          <span class="card-title">团队成员</span><span class="card-sub">角色变更即时生效</span>
        </div>
        <div class="table-wrap">
          <table class="tbl">
            <colgroup>
              <col style="width: 20%" /><col style="width: 20%" /><col style="width: 34%" /><col style="width: 26%" />
            </colgroup>
            <thead><tr><th>用户名</th><th>真实姓名</th><th>角色</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="member in team.members" :key="member.userId">
                <td><span class="mono" style="color: var(--text); font-size: 12px">{{ member.username }}</span></td>
                <td>
                  <div style="display: flex; align-items: center; gap: 7px">
                    <UserAvatar :name="member.name" light />
                    <span>{{ member.name }}</span>
                    <span v-if="!member.active" class="status-dot off" style="font-size: 10.5px"><i></i>禁用</span>
                  </div>
                </td>
                <td>
                  <el-select
                    :model-value="member.role"
                    class="team-role"
                    @change="(value) => changeRole(member, value)"
                  >
                    <el-option
                      v-for="role in ROLE_ORDER"
                      :key="role"
                      :value="role"
                      :label="ROLE_LABELS[role]"
                    />
                  </el-select>
                </td>
                <td>
                  <button type="button" class="btn btn-danger-ghost btn-sm" @click="removeMember(member)">移除成员</button>
                </td>
              </tr>
              <tr v-if="!team.members?.length">
                <td colspan="4">
                  <EmptyState title="团队还没有成员" desc="点击右上角“添加成员”，可多选并统一分配角色" />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <p style="font-size: 11px; color: var(--dim); margin-top: 10px">
        移除成员会二次确认；角色变更后该用户下一次请求立即按新角色鉴权。
      </p>
    </template>

    <el-dialog v-model="addVisible" title="添加团队成员" width="520px" :close-on-click-modal="false">
      <div class="modal-sub" style="margin-bottom: 12px">
        {{ team?.name }} · 可多选，统一分配一个角色
      </div>
      <div class="meta-k" style="margin-bottom: 4px">选择用户</div>
      <div class="check-list">
        <el-checkbox-group v-model="selectedIds" style="display: block">
          <el-checkbox
            v-for="user in availableUsers"
            :key="user.id"
            :value="user.id"
            class="check-row"
          >
            <span class="avatar light" style="width: 24px; height: 24px; border-radius: 4px; font-size: 10px">
              {{ (user.name || '').slice(-2) }}
            </span>
            <span class="cr-main">
              <span class="cr-name">{{ user.name }}</span>
              <span class="cr-sub">{{ user.username }}</span>
            </span>
          </el-checkbox>
        </el-checkbox-group>
        <div v-if="!availableUsers.length" style="padding: 16px; text-align: center; font-size: 12px; color: #8b97a8">
          所有可用用户都已在团队中
        </div>
      </div>
      <div style="margin-top: 14px">
        <div class="meta-k" style="margin-bottom: 4px">统一角色</div>
        <el-select v-model="addRole">
          <el-option v-for="role in ROLE_ORDER" :key="role" :value="role" :label="ROLE_LABELS[role]" />
        </el-select>
      </div>
      <template #footer>
        <button type="button" class="btn btn-ghost" @click="addVisible = false">取消</button>
        <button type="button" class="btn btn-primary" :disabled="addSubmitting" @click="submitAdd">
          {{ addSubmitting ? '添加中…' : '添加所选成员' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>
