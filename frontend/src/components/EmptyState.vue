<script setup>
defineProps({
  title: { type: String, default: '暂无数据' },
  desc: { type: String, default: '' },
})
</script>

<template>
  <div class="empty">
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
      <rect x="3" y="4" width="18" height="16" rx="4" />
      <path d="M8 9h8M8 13h5" />
    </svg>
    <div class="et">{{ title }}</div>
    <div v-if="desc" class="ed">{{ desc }}</div>
    <div v-if="$slots.default" class="eb"><slot /></div>
  </div>
</template>
