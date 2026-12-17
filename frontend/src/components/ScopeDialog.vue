<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { listVersions } from '@/api/project'
import { useScopeStore } from '@/stores/scope'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue'])

const scope = useScopeStore()
const localProjectId = ref(null)
const localVersionId = ref(null)
const localVersions = ref([])
const loadingVersions = ref(false)
const submitting = ref(false)

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value),
})

watch(
  () => props.modelValue,
  async (open) => {
    if (!open) return
    localProjectId.value = scope.projectId
    localVersionId.value = scope.versionId
    localVersions.value = scope.versions
  },
)

async function onProjectChange(projectId) {
  localVersionId.value = null
  loadingVersions.value = true
  try {
    localVersions.value = projectId ? await listVersions(projectId) : []
    localVersionId.value = localVersions.value[0]?.id ?? null
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loadingVersions.value = false
  }
}

async function confirm() {
  if (!localProjectId.value) {
    ElMessage.warning('请选择项目')
    return
  }
  if (!localVersionId.value) {
    ElMessage.warning('该项目下还没有版本，请先在项目管理中创建版本')
    return
  }
  submitting.value = true
  try {
    await scope.switchScope(localProjectId.value, localVersionId.value)
    const project = scope.projects.find((item) => item.id === localProjectId.value)
    const version = localVersions.value.find((item) => item.id === localVersionId.value)
    ElMessage.success(`已切换到 ${project?.name || '项目'} · ${version?.name || '版本'}`)
    visible.value = false
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog
    v-model="visible"
    title="切换项目与版本"
    width="480px"
    :close-on-click-modal="false"
  >
    <div class="modal-sub" style="margin-bottom: 14px">
      选择后会刷新工单列表与看板数据，最近一次选择会记录在本机浏览器。
    </div>
    <el-form label-position="top">
      <el-form-item label="项目">
        <el-select v-model="localProjectId" placeholder="请选择项目" @change="onProjectChange">
          <el-option
            v-for="item in scope.projects"
            :key="item.id"
            :value="item.id"
            :label="`${item.name} · 项目经理 ${item.pmName}`"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="版本" style="margin-bottom: 6px">
        <el-select
          v-model="localVersionId"
          :loading="loadingVersions"
          :placeholder="localVersions.length ? '请选择版本' : '该项目还没有版本'"
          :disabled="!localVersions.length"
        >
          <el-option
            v-for="item in localVersions"
            :key="item.id"
            :value="item.id"
            :label="`${item.name} · ${item.description || '暂无描述'}`"
          />
        </el-select>
      </el-form-item>
    </el-form>
    <p class="dialog-tip">若没有可选项目，请联系项目经理把你加入对应的团队。</p>
    <template #footer>
      <button type="button" class="btn btn-ghost" @click="visible = false">取消</button>
      <button type="button" class="btn btn-primary" :disabled="submitting" @click="confirm">
        {{ submitting ? '切换中…' : '确定，进入工单' }}
      </button>
    </template>
  </el-dialog>
</template>
