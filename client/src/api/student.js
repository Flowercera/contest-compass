import request from './studentRequest'

export function registerStudent(data) {
  return request.post('/student/register', data)
}

export function loginStudent(data) {
  return request.post('/student/login', data)
}

export function sendEmailCode(email) {
  return request.post('/student/email-code', { email })
}

export function getProfile() {
  return request.get('/student/profile')
}

export function updateProfile(data) {
  return request.put('/student/profile', data)
}

export function getFavorites() {
  return request.get('/student/favorites')
}

export function isFavorited(competitionId) {
  return request.get(`/student/favorites/${competitionId}`)
}

export function addFavorite(competitionId) {
  return request.post(`/student/favorites/${competitionId}`)
}

export function removeFavorite(competitionId) {
  return request.delete(`/student/favorites/${competitionId}`)
}

export function getNotifications(params) {
  return request.get('/student/notifications', { params })
}

export function markNotificationRead(id) {
  return request.put(`/student/notifications/${id}/read`)
}

export function markAllNotificationsRead() {
  return request.put('/student/notifications/read-all')
}
