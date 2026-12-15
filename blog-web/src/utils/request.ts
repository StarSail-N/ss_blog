import axios, { type AxiosInstance, type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

/** 统一响应结构，与后端 Result<T> 对应 */
export interface ApiResult<T = any> {
  code: number
  message: string
  data: T
  timestamp: number
}

const service: AxiosInstance = axios.create({
  baseURL: '/api/v1',
  timeout: 15000
})

// ---------- 请求拦截：自动带 Token ----------
service.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// ---------- 响应拦截：拆包 + 统一错误处理 ----------
service.interceptors.response.use(
  (response) => {
    const res = response.data as ApiResult
    // 文件下载等非 JSON 响应直接返回
    if (response.config.responseType === 'blob') return response

    if (res.code !== 0) {
      ElMessage.error(res.message || '请求失败')
      // 40101 是后端业务码；HTTP 401 走下面的 error 分支
      if (res.code === 40101) redirectToLogin()
      return Promise.reject(new Error(res.message))
    }
    return res.data        // 直接把 data 交给业务代码，调用处不用再 .data.data
  },
  (error) => {
    // HTTP 层错误：401 未登录 / 403 无权限 / 5xx
    const status = error.response?.status
    if (status === 401) {
      ElMessage.error('登录已过期，请重新登录')
      redirectToLogin()
    } else if (status === 403) {
      ElMessage.error('没有访问权限')
    } else if (status === 413) {
      ElMessage.error('文件过大，请压缩后重试')
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请检查后端是否启动')
    }
    return Promise.reject(error)
  }
)

let redirecting = false
function redirectToLogin() {
  if (redirecting) return          // 防止多个并发请求同时跳转
  redirecting = true
  localStorage.removeItem('token')
  localStorage.removeItem('username')   // 与登录态一起清，避免账号页错误标记"当前登录"
  localStorage.removeItem('username')   // 与登录态一起清，避免账号页错误标记"当前登录"
  const redirect = encodeURIComponent(location.pathname + location.search)
  location.href = `/login?redirect=${redirect}`
}

/** 泛型请求方法，让调用处能拿到准确类型 */
export function get<T>(url: string, params?: object, config?: AxiosRequestConfig): Promise<T> {
  return service.get(url, { params, ...config }) as unknown as Promise<T>
}
export function post<T>(url: string, data?: object, config?: AxiosRequestConfig): Promise<T> {
  return service.post(url, data, config) as unknown as Promise<T>
}
export function put<T>(url: string, data?: object): Promise<T> {
  return service.put(url, data) as unknown as Promise<T>
}
export function del<T>(url: string): Promise<T> {
  return service.delete(url) as unknown as Promise<T>
}
/** PATCH：用于局部更新，如文章发布/下架状态切换 */
export function patch<T>(url: string, data?: object): Promise<T> {
  return service.patch(url, data) as unknown as Promise<T>
}

/**
 * 上传文件。
 * 必须用 FormData 而不是 JSON —— 文件走二进制流，字段名要和后端 @RequestParam 对齐。
 * 这里不手动设 Content-Type，交给浏览器自动加 boundary，手写反而会丢 boundary 导致后端解析失败。
 */
export function upload<T>(url: string, file: File, extra?: Record<string, string>): Promise<T> {
  const fd = new FormData()
  fd.append('file', file)
  Object.entries(extra || {}).forEach(([k, v]) => fd.append(k, v))
  return service.post(url, fd) as unknown as Promise<T>
}

export default service