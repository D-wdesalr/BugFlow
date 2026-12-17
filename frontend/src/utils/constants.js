export const STATUS_META = {
  NEW: { label: '新建', cls: 's-new' },
  PROCESSING: { label: '处理中', cls: 's-processing' },
  RETEST: { label: '复测', cls: 's-retest' },
  CLOSED: { label: '已关闭', cls: 's-closed' },
}

export const STATUS_ORDER = ['NEW', 'PROCESSING', 'RETEST', 'CLOSED']

export const PRIORITY_META = {
  URGENT: { label: '紧急', cls: 'pri-urgent' },
  HIGH: { label: '高', cls: 'pri-high' },
  MEDIUM: { label: '中', cls: 'pri-medium' },
  LOW: { label: '低', cls: 'pri-low' },
}

export const PRIORITY_ORDER = ['URGENT', 'HIGH', 'MEDIUM', 'LOW']

export const ROLE_LABELS = {
  ADMIN: '管理员',
  PM: '项目经理',
  DEV_MGR: '开发经理',
  DEVELOPER: '开发人员',
  TESTER: '测试人员',
}

export const ROLE_ORDER = ['ADMIN', 'PM', 'DEV_MGR', 'DEVELOPER', 'TESTER']

/** 与 algorithm-service / 后端分类结果保持一致的分类枚举 */
export const CATEGORIES = ['UI Bug', '逻辑错误', '性能问题', '安全漏洞', '其他']

/** 原型中的演示身份，正式登录由 JWT + 团队角色决定 */
export const DEMO_ACCOUNTS = [
  { key: 'tester', label: '测试人员', username: 'linjh', desc: '提交缺陷、复测关闭' },
  { key: 'developer', label: '开发人员', username: 'chenyr', desc: '接受工单、修复提交' },
  { key: 'devmanager', label: '开发经理', username: 'zhaoqm', desc: '团队与修复质量跟进' },
  { key: 'pm', label: '项目经理', username: 'shenshn', desc: '项目与版本、团队管理' },
  { key: 'admin', label: '管理员', username: 'gaowei', desc: '全部权限与用户管理' },
]

export const DEMO_PASSWORD = 'bugflow2026'

export const statusLabel = (code) => STATUS_META[code]?.label || code || '—'

export const priorityLabel = (code) => PRIORITY_META[code]?.label || code || '—'

export const roleLabel = (role) => ROLE_LABELS[role] || role || ''

/** 当前用户在某团队中的角色 */
export function roleOfTeam(user, teamId) {
  if (!user || !teamId) return null
  return (user.roles || []).find((item) => item.teamId === teamId)?.role || null
}
