import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({ baseURL: '/api', timeout: 10000 })

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  res => {
    if (res.data.code === 0) {
      // 静默请求（如未读角标轮询）不弹错误提示
      if (!res.config.silent) ElMessage.error(res.data.msg)
      return Promise.reject(res.data.msg)
    }
    return res.data
  },
  err => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/admin/login'
    }
    // 静默请求（如列表自动刷新）失败时不打扰管理员
    if (!err.config?.silent) {
      ElMessage.error(err.response?.data?.msg || '请求失败')
    }
    return Promise.reject(err)
  }
)

export default request
