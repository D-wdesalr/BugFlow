<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createIssue } from '@/api/issue'
import { useAuthStore } from '@/stores/auth'
import { useScopeStore } from '@/stores/scope'
import { CATEGORIES, PRIORITY_ORDER, PRIORITY_META } from '@/utils/constants'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue', 'created'])

const scope = useScopeStore()
const auth = useAuthStore()

const formRef = ref(null)
const submitting = ref(false)
const dupVisible = ref(false)
const dupCandidates = ref([])
const form = reactive({
  title: '',
  description: '',
  priority: 'MEDIUM',
  category: '',
})

const rules = {
  title: [
    { required: true, message: '请填写标题', trigger: 'blur' },
    { max: 80, message: '标题不能超过 80 个字符', trigger: 'blur' },
  ],
  description: [
    { required: true, message: '请填写描述', trigger: 'blur' },
    { min: 8, message: '描述至少 8 个字符，写清复现步骤或现象', trigger: 'blur' },
    { max: 4000, message: '描述不能超过 4000 个字符', trigger: 'blur' },
  ],
}

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value),
})

watch(
  () => props.modelValue,
  async (open) => {
    if (!open) return
    form.title = ''
    form.description = ''
    form.priority = 'MEDIUM'
    form.category = ''
    dupVisible.value = false
    dupCandidates.value = []
    await nextTick()
    formRef.value?.clearValidate()
  },
)

async function submit(ignoreDuplicate = false) {
  if (!ignoreDuplicate) {
    try {
      await formRef.value.validate()
    } catch {
      return
    }
  }

  submitting.value = true
  try {
    const result = await createIssue({
      projectId: scope.projectId,
      versionId: scope.versionId,
      title: form.title.trim(),
      description: form.description.trim(),
      priority: form.priority,
      category: form.category || null,
      confirmDuplicate: ignoreDuplicate,
    })
    ElMessage.success(`工单 ${result.issue?.issueNo || ''} 已创建`)
    emit('created', result.issue)
    dupVisible.value = false
    visible.value = false
  } catch (error) {
    if (!ignoreDuplicate && error.code === 40901 && error.data?.duplicateCheck) {
      dupCandidates.value = error.data.duplicateCheck.candidates || []
      dupVisible.value = true
      return
    }
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog
    v-model="visible"
    title="新建工单"
    width="560px"
    :close-on-click-modal="false"
  >
    <div class="modal-sub" style="margin-bottom: 12px">
      测试人员提交缺陷，进入当前项目版本的处理队列
    </div>

    <div class="warn-note">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M12 3l9 16H3z" /><path d="M12 9v4M12 16h.01" />
      </svg>
      <span>
        提交后会先调用查重算法，相似度 ≥ 80% 时需确认才可提交；创建成功后异步调用分类算法自动标注分类。
      </span>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="标题" prop="title">
        <el-input
          v-model="form.title"
          maxlength="80"
          show-word-limit
          placeholder="用一句话描述现象，例如：订单列表导出偶发失败"
        />
      </el-form-item>
      <p class="dup-demo-hint">
        查重演示：输入 <code>订单列表导出偶发失败</code> 可命中当前版本已有工单。
      </p>
      <el-form-item label="描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="5"
          maxlength="4000"
          show-word-limit
          placeholder="复现步骤、预期结果、实际结果、环境信息…"
        />
      </el-form-item>
      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 14px">
        <el-form-item label="优先级">
          <el-select v-model="form.priority">
            <el-option
              v-for="item in PRIORITY_ORDER"
              :key="item"
              :value="item"
              :label="PRIORITY_META[item].label"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="分类（可稍后由算法推荐）">
          <el-select v-model="form.category" clearable placeholder="待算法推荐">
            <el-option v-for="item in CATEGORIES" :key="item" :value="item" :label="item" />
          </el-select>
        </el-form-item>
      </div>
    </el-form>

    <div class="mini-meta">
      <span>项目 {{ scope.currentProject?.name || '—' }}</span>
      <span>版本 {{ scope.currentVersion?.name || '—' }}</span>
      <span>创建人 {{ auth.user?.name || '—' }}</span>
    </div>

    <template #footer>
      <div style="display: flex; align-items: center; gap: 8px">
        <span class="dialog-tip" style="flex: 1">工单编号自动生成：BUG-P{项目}-V{版本}-{序号}</span>
        <button type="button" class="btn btn-ghost" @click="visible = false">取消</button>
        <button type="button" class="btn btn-primary" :disabled="submitting" @click="submit(false)">
          {{ submitting ? '提交中…' : '提交并查重' }}
        </button>
      </div>
    </template>
  </el-dialog>

  <el-dialog v-model="dupVisible" title="发现可能重复的工单" width="540px" append-to-body>
    <div class="modal-sub" style="margin-bottom: 12px">
      查重算法返回相似度 ≥ 80%，请确认是否仍然提交
    </div>
    <div class="warn-note">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M12 3l9 16H3z" /><path d="M12 9v4M12 16h.01" />
      </svg>
      <span>
        系统在「{{ scope.currentVersion?.name }}」中找到 {{ dupCandidates.length }} 条高相似工单。
        重复提交会增加处理成本，建议先查看原工单进展。
      </span>
    </div>
    <div class="dup-list">
      <div v-for="item in dupCandidates" :key="item.issueId" class="dup-item">
        <div class="dt">
          {{ item.title }}
          <span class="dup-score">{{ Math.round(item.similarity * 100) }}%</span>
        </div>
        <div class="dm">
          <span>{{ item.issueNo }}</span>
          <span>{{ item.status }}</span>
        </div>
      </div>
    </div>
    <p class="dialog-tip" style="margin-top: 12px">
      忽略后仍会以新工单提交，查重结果会记入创建日志。
    </p>
    <template #footer>
      <div style="display: flex; align-items: center; gap: 8px">
        <span class="dialog-tip" style="flex: 1">相似度由查重算法按标题与描述计算</span>
        <button type="button" class="btn btn-ghost" @click="dupVisible = false">取消，返回修改</button>
        <button type="button" class="btn btn-primary" :disabled="submitting" @click="submit(true)">
          {{ submitting ? '提交中…' : '忽略并提交' }}
        </button>
      </div>
    </template>
  </el-dialog>
</template>
