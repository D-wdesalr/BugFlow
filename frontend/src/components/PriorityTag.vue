<script setup>
import { computed } from 'vue'
import { PRIORITY_META } from '@/utils/constants'

const props = defineProps({
  priority: { type: String, default: '' },
  suffix: { type: Boolean, default: false },
})

const meta = computed(
  () => PRIORITY_META[props.priority] || { label: props.priority || '—', cls: 'pri-medium' },
)
</script>

<template>
  <span class="pri" :class="meta.cls"><i></i>{{ meta.label }}{{ suffix ? '优先级' : '' }}</span>
</template>
