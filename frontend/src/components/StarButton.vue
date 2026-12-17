<script setup>
defineProps({
  active: { type: Boolean, default: false },
})

const emit = defineEmits(['toggle'])
</script>

<template>
  <button
    type="button"
    class="star"
    :class="{ on: active }"
    :aria-label="active ? '取消收藏' : '收藏'"
    :title="active ? '取消收藏' : '收藏'"
    @click.stop="emit('toggle')"
  >
    <svg
      viewBox="0 0 24 24"
      :fill="active ? 'currentColor' : 'none'"
      stroke="currentColor"
      stroke-width="1.7"
      stroke-linejoin="round"
    >
      <path d="M12 3.4l2.6 5.5 6 .8-4.4 4.2 1.1 6-5.3-2.9-5.3 2.9 1.1-6L3.4 9.7l6-.8z" />
    </svg>
  </button>
</template>
