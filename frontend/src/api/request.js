import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const service = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('codehive_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function doLogout() {
  localStorage.removeItem('codehive_token')
  localStorage.removeItem('codehive_user')
  if (router.currentRoute.value.path !== '/login') {
    router.push('/login')
  }
}

service.interceptors.response.use(
  (response) => {
    // 文件流（CSV 导出）直接返回完整 response
    if (response.config.responseType === 'blob') {
      return response
    }
    const res = response.data
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 200) {
        return res.data
      }
      if (res.code === 401) {
        ElMessage.error(res.message || '登录已过期，请重新登录')
        doLogout()
        return Promise.reject(new Error(res.message || 'Unauthorized'))
      }
      ElMessage.error(res.message || '操作失败')
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res
  },
  (error) => {
    const status = error?.response?.status
    let msg = error?.response?.data?.message || error.message || '网络异常'
    if (status === 401) {
      msg = '登录已过期，请重新登录'
      doLogout()
    }
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default service