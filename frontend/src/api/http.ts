import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 生产环境由 Nginx 把 /api 反代到 Spring Boot；开发环境由 Vite 代理，
 * 因此这里统一使用相对路径，不写死后端地址。
 */
const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const data = error?.response?.data
    let message: string = data?.message || error?.message || '请求失败'
    if (Array.isArray(data?.details) && data.details.length > 0) {
      message = `${message}：${data.details.join('；')}`
    }
    if (!error?.response) {
      message = '无法连接后端服务，请确认容器已启动'
    }
    ElMessage.error(message)
    return Promise.reject(error)
  },
)

export default http
