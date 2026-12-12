import request from './request'

export function getStudents(params) {
  return request.get('/admin/students', { params })
}

export function updateStudentStatus(id, status) {
  return request.put(`/admin/students/${id}/status`, { status })
}
