export function fmtDateTime(v, withSec = false) {
  if (!v) return '—'
  const s = String(v).replace('T', ' ')
  return withSec ? s.slice(0, 19) : s.slice(0, 16)
}

export function fmtDate(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 10)
}

export function toInputDateTime(v) {
  if (!v) return ''
  return String(v).replace('T', ' ').slice(0, 19)
}

export function fromInputDateTime(v) {
  if (!v) return null
  return String(v).replace(' ', 'T')
}

export const TYPE_LABEL = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  JUDGE: '判断题',
  SHORT: '简答题',
  CODE: '编程题',
}

export const TYPE_TAG = {
  SINGLE: 'primary',
  MULTIPLE: 'warning',
  JUDGE: 'success',
  SHORT: 'danger',
  CODE: 'info',
}

export const DIFF_LABEL = { 1: '基础', 2: '中等', 3: '较难' }
export const DIFF_TAG = { 1: 'success', 2: 'warning', 3: 'danger' }

export function asgStatusLabel(s) {
  return { DRAFT: '草稿', PUBLISHED: '进行中', CLOSED: '已截止' }[s] || s
}
export function asgStatusTag(s) {
  return { DRAFT: 'info', PUBLISHED: 'success', CLOSED: 'warning' }[s] || 'info'
}

export function studentStatusInfo(a) {
  const ds = a.displayStatus
  if (ds === 'GRADED') return { label: '已批改', tag: 'success' }
  if (ds === 'SUBMITTED') return { label: '待批改', tag: 'primary' }
  if (a.submissionStatus === 'DRAFT') return { label: '草稿中', tag: 'info' }
  if (ds === 'UPCOMING') return { label: '未开始', tag: 'info' }
  if (ds === 'TODO') return { label: a.allowLate && isPast(a.deadline) ? '可迟交' : '待完成', tag: 'warning' }
  if (ds === 'EXPIRED') return { label: '已过期', tag: 'danger' }
  if (ds === 'CLOSED') return { label: '已截止', tag: 'info' }
  return { label: '未知', tag: 'info' }
}

export function isPast(deadline) {
  if (!deadline) return false
  return new Date(String(deadline).replace(' ', 'T')).getTime() < Date.now()
}

export const SUB_STATUS_LABEL = { DRAFT: '草稿', SUBMITTED: '待批改', GRADED: '已批改' }
export const SUB_STATUS_TAG = { DRAFT: 'info', SUBMITTED: 'primary', GRADED: 'success' }

export const APPEAL_STATUS_LABEL = { PENDING: '待处理', ACCEPTED: '已采纳', REJECTED: '已驳回' }
export const APPEAL_STATUS_TAG = { PENDING: 'warning', ACCEPTED: 'success', REJECTED: 'danger' }

export function parseOptions(optionsJson) {
  if (!optionsJson) return []
  try {
    const arr = JSON.parse(optionsJson)
    if (Array.isArray(arr)) return arr
    return Object.entries(arr).map(([key, text]) => ({ key, text }))
  } catch (e) {
    return []
  }
}

export function answerDisplay(type, raw) {
  if (raw === null || raw === undefined || raw === '') return '未作答'
  const s = String(raw)
  if (type === 'JUDGE') return s === 'T' || s.toUpperCase() === 'TRUE' ? '正确（T）' : '错误（F）'
  return s.split('').join(' ')
}

export function rateColor(rate) {
  if (rate >= 90) return '#10b981'
  if (rate >= 80) return '#4f46e5'
  if (rate >= 70) return '#0ea5e9'
  if (rate >= 60) return '#f59e0b'
  return '#f43f5e'
}

export function downloadBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}

export function greeting() {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 11) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
}

export function fmtSeconds(sec) {
  if (sec <= 0) return '00:00:00'
  const d = Math.floor(sec / 86400)
  const h = Math.floor((sec % 86400) / 3600)
  const m = Math.floor((sec % 3600) / 60)
  const s = sec % 60
  const p = (n) => String(n).padStart(2, '0')
  return d > 0 ? `${d} 天 ${p(h)}:${p(m)}:${p(s)}` : `${p(h)}:${p(m)}:${p(s)}`
}