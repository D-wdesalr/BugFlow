<script setup>
import { computed } from 'vue'
import { STATUS_META } from '@/utils/constants'

const props = defineProps({
  status: { type: String, default: '' },
})

const meta = computed(() => STATUS_META[props.status] || { label: props.status || '—', cls: 's-new' })
</script>

<template>
  <span class="pill" :class="meta.cls"><i class="pd"></i>{{ meta.label }}</span>
</template>
