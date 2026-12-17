<script setup>
import { computed } from 'vue'

const props = defineProps({
  page: { type: Number, default: 1 },
  pages: { type: Number, default: 1 },
  total: { type: Number, default: 0 },
  size: { type: Number, default: 20 },
  unit: { type: String, default: '条' },
})
const emit = defineEmits(['change'])

const items = computed(() => {
  const count = props.pages
  if (count <= 5) return Array.from({ length: count }, (_, index) => index + 1)
  const start = Math.max(1, Math.min(props.page - 2, count - 4))
  return Array.from({ length: 5 }, (_, index) => start + index)
})

function go(target) {
  if (target < 1 || target > props.pages || target === props.page) return
  emit('change', target)
}
</script>

<template>
  <div v-if="total > 0" class="pager">
    <div class="pager-info">共 {{ total }} {{ unit }} · 每页 {{ size }} {{ unit }} · 第 {{ page }} / {{ pages }} 页</div>
    <div class="pager-btns">
      <button type="button" class="pg" :disabled="page <= 1" aria-label="上一页" @click="go(page - 1)">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M15 6l-6 6 6 6" /></svg>
      </button>
      <button
        v-for="item in items"
        :key="item"
        type="button"
        class="pg"
        :class="{ active: item === page }"
        @click="go(item)"
      >{{ item }}</button>
      <button type="button" class="pg" :disabled="page >= pages" aria-label="下一页" @click="go(page + 1)">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M9 6l6 6-6 6" /></svg>
      </button>
    </div>
  </div>
</template>
