import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({ baseURL: '/api', timeout: 10000 })

function getStudentToken() {
  try {
    return JSON.parse(localStorage.getItem('studentAuth'))?.token || ''
  } catch {
    return ''
  }
}

request.interceptors.request.use(config => {
  const token = getStudentToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  res => {
    if (res.data.code === 0) {
      ElMessage.error(res.data.msg)
      return Promise.reject(res.data.msg)
    }
    return res.data
  },
  err => {
    if (err.response?.status === 401) {
      // 只清理学生登录态，管理端 token 不受影响
      localStorage.removeItem('studentAuth')
      // 优先展示后端消息（如“账号已被禁用”），否则兜底登录过期
      ElMessage.error(err.response?.data?.msg || '登录已过期，请重新登录')
      window.location.href = '/?login=student'
      return Promise.reject(err)
    }
    ElMessage.error(err.response?.data?.msg || '请求失败')
    return Promise.reject(err)
  }
)

export default request
