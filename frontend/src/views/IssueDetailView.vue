<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { favoriteIssue, getIssue, transitionIssue } from '@/api/issue'
import { useAuthStore } from '@/stores/auth'
import { useScopeStore } from '@/stores/scope'
import { roleLabel, roleOfTeam } from '@/utils/constants'
import { formatDateTime } from '@/utils/format'
import EmptyState from '@/components/EmptyState.vue'
import PriorityTag from '@/components/PriorityTag.vue'
import StarButton from '@/components/StarButton.vue'
import StatusPill from '@/components/StatusPill.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const scope = useScopeStore()

const issue = ref(null)
const loading = ref(false)
const errorText = ref('')
const actionDialog = reactive({ visible: false, action: null, note: '', submitting: false })

const roleInVersionTeam = computed(() => {
  if (!issue.value) return null
  const version = scope.versions.find((item) => item.id === issue.value.versionId)
  return roleOfTeam(auth.user, version?.teamId)
})

const roleText = computed(() => roleLabel(roleInVersionTeam.value) || '当前身份')

async function load() {
  loading.value = true
  errorText.value = ''
  try {
    issue.value = await getIssue(route.params.id)
  } catch (error) {
    issue.value = null
    errorText.value = error.message
  } finally {
    loading.value = false
  }
}

async function toggleFavorite() {
  if (!issue.value) return
  const next = !issue.value.favorite
  try {
    await favoriteIssue(issue.value.id, next)
    issue.value.favorite = next
    ElMessage.success(next ? `已收藏 ${issue.value.issueNo}` : `已取消收藏 ${issue.value.issueNo}`)
  } catch (error) {
    ElMessage.error(error.message)
  }
}

function openAction(action) {
  actionDialog.action = action
  actionDialog.note = ''
  actionDialog.visible = true
}

async function confirmAction() {
  if (!actionDialog.action) return
  actionDialog.submitting = true
  try {
    const result = await transitionIssue(issue.value.id, {
      action: actionDialog.action.action,
      note: actionDialog.note.trim() || null,
    })
    issue.value = result
    actionDialog.visible = false
    ElMessage.success(`状态已更新为「${result.statusLabel}」`)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    actionDialog.submitting = false
  }
}

function dotClass(log) {
  if (log.toStatus === 'CLOSED') return 'green'
  if (log.toStatus === 'NEW' || !log.toStatus) return 'gray'
  return ''
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<template>
  <div v-loading="loading">
    <button type="button" class="back-link" @click="router.push('/issues')">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M15 6l-6 6 6 6" /></svg>
      返回工单列表
    </button>

    <div v-if="errorText" class="card">
      <EmptyState title="无法加载该工单" :desc="errorText">
        <button type="button" class="btn btn-ghost btn-sm" @click="router.push('/issues')">返回列表</button>
      </EmptyState>
    </div>

    <template v-if="issue">
      <div class="detail-top">
        <div class="detail-inner">
          <div class="detail-kicker">
            <span class="mono">{{ issue.issueNo }}</span>
            <StatusPill :status="issue.status" />
            <PriorityTag :priority="issue.priority" suffix />
            <span class="muted" style="font-size: 11px">{{ issue.projectName }} · {{ issue.versionName }}</span>
          </div>
          <h1 class="detail-title">{{ issue.title }}</h1>
          <StarButton class="detail-star" :active="issue.favorite" @toggle="toggleFavorite" />

          <div class="meta-grid">
            <div>
              <div class="meta-k">分类（算法标注）</div>
              <div class="meta-v">
                {{ issue.category || '待标注' }}
                <span v-if="issue.category === '算法标注中'" class="muted" style="font-size: 10px">· 调用中</span>
              </div>
            </div>
            <div>
              <div class="meta-k">创建人</div>
              <div class="meta-v"><UserAvatar :name="issue.creatorName" light />{{ issue.creatorName }}</div>
            </div>
            <div>
              <div class="meta-k">指派人</div>
              <div class="meta-v">
                <template v-if="issue.assigneeName">
                  <UserAvatar :name="issue.assigneeName" light />{{ issue.assigneeName }}
                </template>
                <span v-else class="muted">未指派</span>
              </div>
            </div>
            <div>
              <div class="meta-k">创建时间</div>
              <div class="meta-v mono" style="font-size: 11.5px">{{ formatDateTime(issue.createdAt) }}</div>
            </div>
          </div>
        </div>
      </div>

      <div class="section-card">
        <div class="section-head">问题描述</div>
        <div class="section-body">
          <div class="desc-body">{{ issue.description }}</div>
          <div class="attach-line">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M10 13a5 5 0 0 0 7 0l2-2a5 5 0 0 0-7-7l-1 1" />
              <path d="M14 11a5 5 0 0 0-7 0l-2 2a5 5 0 0 0 7 7l1-1" />
            </svg>
            关联项目 {{ issue.projectName }} · 版本 {{ issue.versionName }}
          </div>
        </div>
      </div>

      <div class="section-card">
        <div class="section-head">
          <span>操作</span><span class="card-sub">按当前状态与团队角色实时计算</span>
        </div>
        <div class="section-body">
          <div v-if="issue.availableActions?.length" class="action-row">
            <button
              v-for="action in issue.availableActions"
              :key="action.action"
              type="button"
              class="btn"
              :class="action.danger ? 'btn-danger-ghost' : 'btn-primary'"
              @click="openAction(action)"
            >
              {{ action.label }}
            </button>
          </div>
          <div v-else class="state-hint">
            当前身份（{{ roleText }}）在「{{ issue.statusLabel }}」状态下没有可用操作。
            修复完成会直接进入复测，由测试人员复测通过后关闭；已关闭工单仅项目经理与管理员可重新开启。
          </div>
          <p class="action-note">每次操作都需要二次确认，确认后写入操作日志并刷新状态。</p>
        </div>
      </div>

      <div class="section-card">
        <div class="section-head">
          <span>操作历史</span><span class="card-sub">{{ issue.logs?.length || 0 }} 条记录</span>
        </div>
        <div class="section-body">
          <div v-if="issue.logs?.length" class="timeline">
            <div v-for="log in issue.logs" :key="log.id" class="tl-item">
              <div class="tl-time">{{ formatDateTime(log.time) }}</div>
              <div class="tl-axis"><span class="tl-line"></span><span class="tl-dot" :class="dotClass(log)"></span></div>
              <div class="tl-body">
                <b>{{ log.operatorName }}</b>
                <span class="tl-actor">{{ log.operatorRoleLabel || '团队成员' }}</span>
                <p>
                  {{ log.action }}
                  <template v-if="log.fromStatusLabel">
                    ：<StatusPill class="tl-pill" :status="log.fromStatus" />
                    <span style="color: var(--dim)">→</span>
                    <StatusPill class="tl-pill" :status="log.toStatus" />
                  </template>
                </p>
                <div v-if="log.note" class="tl-quote">{{ log.note }}</div>
              </div>
            </div>
          </div>
          <div v-else class="muted" style="font-size: 12px">暂无操作日志</div>
        </div>
      </div>
    </template>

    <el-dialog v-model="actionDialog.visible" title="确认执行此操作？" width="480px" :close-on-click-modal="false">
      <template v-if="issue && actionDialog.action">
        <p class="confirm-text">
          即将对工单 <b>{{ issue.issueNo }}</b> 执行 <b>{{ actionDialog.action.label }}</b>。
        </p>
        <p class="confirm-text" style="margin-top: 6px">
          状态变更：<StatusPill :status="issue.status" />
          <span style="color: var(--dim); margin: 0 6px">→</span>
          <StatusPill :status="actionDialog.action.targetStatus" />
        </p>
        <div style="margin-top: 14px">
          <div class="meta-k" style="margin-bottom: 4px">备注（可选，写入操作日志）</div>
          <el-input
            v-model="actionDialog.note"
            maxlength="500"
            placeholder="例如：已补充自测记录 / 复测环境与开发一致"
          />
        </div>
      </template>
      <template #footer>
        <div style="display: flex; align-items: center; gap: 8px">
          <span class="dialog-tip" style="flex: 1">此操作会写入工单操作日志</span>
          <button type="button" class="btn btn-ghost" @click="actionDialog.visible = false">取消</button>
          <button
            type="button"
            class="btn"
            :class="actionDialog.action?.danger ? 'btn-danger' : 'btn-primary'"
            :disabled="actionDialog.submitting"
            @click="confirmAction"
          >
            {{ actionDialog.submitting ? '提交中…' : actionDialog.action?.label }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>
