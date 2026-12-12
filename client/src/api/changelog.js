import request from './request'

export function getPublicChangelogs() {
  return request.get('/public/changelogs')
}

export function getAdminChangelogs(params) {
  return request.get('/admin/changelogs', { params })
}

export function getAdminChangelogDetail(id) {
  return request.get(`/admin/changelogs/${id}`)
}

export function createChangelog(data) {
  return request.post('/admin/changelogs', data)
}

export function updateChangelog(id, data) {
  return request.put(`/admin/changelogs/${id}`, data)
}

export function updateChangelogStatus(id, status) {
  return request.put(`/admin/changelogs/${id}/status`, { status })
}

export function deleteChangelog(id) {
  return request.delete(`/admin/changelogs/${id}`)
}
