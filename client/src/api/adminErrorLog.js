import request from './request'

export function getErrorLogs(params, config = {}) {
  return request.get('/admin/error-logs', { params, ...config })
}

export function getErrorLogUnreadCount(config = {}) {
  return request.get('/admin/error-logs/unread-count', config)
}

export function getErrorLogDetail(id) {
  return request.get(`/admin/error-logs/${id}`)
}

export function markErrorLogRead(id) {
  return request.put(`/admin/error-logs/${id}/read`)
}

export function markAllErrorLogsRead() {
  return request.put('/admin/error-logs/read-all')
}
