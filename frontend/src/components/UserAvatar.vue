<script setup>
import { computed } from 'vue'
import { initials } from '@/utils/format'

const props = defineProps({
  name: { type: String, default: '' },
  light: { type: Boolean, default: false },
})

const text = computed(() => initials(props.name))
</script>

<template>
  <span class="avatar" :class="{ light }">{{ text }}</span>
</template>
