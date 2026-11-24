export const levelMap = { 1: '省级', 2: '国家级', 3: '国际级' }
export const levelColors = { 1: 'success', 2: 'warning', 3: 'danger' }
export const categoryMap = {
  1: '学科竞赛',
  2: '创新创业',
  3: '设计创意',
  4: '文体活动',
  5: '职业技能',
  6: '其他'
}
export const organizerTypeMap = { 1: '政府', 2: '学会', 3: '高校', 4: '企业', 5: '其他' }
export const statusMap = { 0: '草稿', 1: '已发布', 2: '已截止' }
export const statusColors = { 0: 'info', 1: 'success', 2: 'warning' }

export const subjectOptions = [
  '数学', '物理', '化学', '生物', '计算机', '电子电气', '机械', '土木建筑',
  '环境能源', '经管', '金融', '法学', '公共管理', '外语', '文学', '新闻传播',
  '艺术设计', '医学', '体育', '综合'
]

export function isUrgent(deadline) {
  if (!deadline) return false
  const diff = new Date(deadline).getTime() - Date.now()
  return diff > 0 && diff < 7 * 24 * 60 * 60 * 1000
}

export function isExpired(deadline) {
  if (!deadline) return false
  return new Date(deadline).getTime() < Date.now()
}

export function formatDate(dateStr) {
  if (!dateStr) return ''
  return dateStr
}

export function formatDateRange(start, end) {
  if (!start && !end) return ''
  if (start && end) return `${start} ~ ${end}`
  return start ? `${start} 起` : `${end} 截止`
}
