import request from './request'
import studentRequest from './studentRequest'

// ---------- 公开端 ----------
export function getPublicCompetitions(params) {
  return request.get('/public/competitions', { params })
}

export function getPublicCompetitionDetail(id) {
  return request.get(`/public/competitions/${id}`)
}

// 浏览上报：登录学生自动携带 token 以便按用户去重，游客不带
export function reportCompetitionView(id) {
  return studentRequest.post(`/public/competitions/${id}/view`)
}

export function getTimeline() {
  return request.get('/public/competitions/timeline')
}

// ---------- 管理端 ----------
export function getAdminCompetitions(params) {
  return request.get('/admin/competitions', { params })
}

export function getAdminCompetitionDetail(id) {
  return request.get(`/admin/competitions/${id}`)
}

export function createCompetition(data) {
  return request.post('/admin/competitions', data)
}

export function updateCompetition(id, data) {
  return request.put(`/admin/competitions/${id}`, data)
}

export function deleteCompetition(id) {
  return request.delete(`/admin/competitions/${id}`)
}

export function updateCompetitionStatus(id, status) {
  return request.put(`/admin/competitions/${id}/status`, { status })
}
