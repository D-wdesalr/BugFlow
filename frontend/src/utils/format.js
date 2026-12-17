/** 后端返回 yyyy-MM-dd HH:mm:ss，列表统一展示到分钟 */
export function formatDateTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function formatDate(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 10)
}

/** 头像文字：中文姓名取后两个字，英文取前两位 */
export function initials(name) {
  const text = String(name || '').trim()
  if (!text) return '—'
  return text.length > 2 ? text.slice(-2) : text
}

export function todayText() {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

export function percent(value) {
  return `${Math.round((value || 0) * 100)}%`
}
