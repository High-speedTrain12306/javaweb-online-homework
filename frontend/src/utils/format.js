// 通用展示工具

export const ROLE_LABEL = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }

export const ROLE_TAG = { ADMIN: 'danger', TEACHER: 'warning', STUDENT: 'success' }

export const HW_STATUS = {
  0: { text: '草稿', type: 'info' },
  1: { text: '已发布', type: 'success' },
}

export const SUB_STATUS = {
  1: { text: '待批改', type: 'warning' },
  2: { text: '已批改', type: 'success' },
  3: { text: '已退回', type: 'danger' },
}

export const SUB_CODE = {
  UNSUBMITTED: { text: '未提交', type: 'info' },
  PENDING: { text: '待批改', type: 'warning' },
  GRADED: { text: '已批改', type: 'success' },
  RETURNED: { text: '已退回', type: 'danger' },
}

export const MY_STATUS = {
  TODO: { text: '待提交', type: 'warning' },
  SUBMITTED: { text: '待批改', type: 'primary' },
  GRADED: { text: '已批改', type: 'success' },
  RETURNED: { text: '已退回', type: 'danger' },
  OVERDUE: { text: '已截止未交', type: 'info' },
}

export const COURSE_TYPE = {
  1: { text: '必修', type: 'danger' },
  2: { text: '选修', type: 'warning' },
}

export const CLASS_STATUS = {
  0: { text: '未开课', type: 'info' },
  1: { text: '进行中', type: 'success' },
  2: { text: '已结课', type: 'info' },
}

export const GENDER = { 0: '未设置', 1: '男', 2: '女' }

export function parseDate(str) {
  if (!str) return null
  const d = new Date(String(str).replace(/-/g, '/'))
  return Number.isNaN(d.getTime()) ? null : d
}

export function shortTime(str) {
  return str ? String(str).slice(0, 16) : '—'
}

export function shortDate(str) {
  return str ? String(str).slice(0, 10) : '—'
}

export function isOverdue(deadline) {
  const d = parseDate(deadline)
  return d ? Date.now() > d.getTime() : false
}

/** 截止倒计时文字，如：剩余 13.8 小时 / 已截止 */
export function remainText(deadline) {
  const d = parseDate(deadline)
  if (!d) return '—'
  const diff = d.getTime() - Date.now()
  if (diff <= 0) return '已截止'
  const hours = diff / 3600000
  if (hours < 1) return '不足 1 小时'
  if (hours < 48) return `剩余 ${hours.toFixed(1)} 小时`
  return `剩余 ${Math.floor(hours / 24)} 天`
}

export function formatSize(bytes) {
  if (bytes == null) return '—'
  const n = Number(bytes)
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`
  return `${(n / 1024 / 1024).toFixed(1)} MB`
}

/** 去掉对象里的空字符串 / null，避免筛选参数传空 */
export function cleanParams(obj) {
  const out = {}
  Object.entries(obj).forEach(([k, v]) => {
    if (v !== '' && v !== null && v !== undefined) out[k] = v
  })
  return out
}