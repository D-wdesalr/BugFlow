import axios from 'axios'

export const TOKEN_KEY = 'bugflow.token'
export const SCOPE_KEY = 'bugflow.scope'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000,
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/**
 * 后端统一返回 { code, message, data }，code === 0 表示成功。
 * 拦截器直接把 data 抛给调用方；业务错误抛出带 code/status/data 的 Error，
 * 其中 40901（查重命中）的 data 是 CreateIssueResult，需要前端二次确认。
 */
http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number') {
      if (body.code !== 0) {
        const error = new Error(body.message || '请求失败')
        error.code = body.code
        error.status = response.status
        error.data = body.data
        return Promise.reject(error)
      }
      return body.data
    }
    return body
  },
  (error) => {
    const response = error.response
    const body = response?.data
    const wrapped = new Error(body?.message || error.message || '网络异常，请稍后重试')
    wrapped.code = body?.code ?? -1
    wrapped.status = response?.status
    wrapped.data = body?.data

    if (response?.status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
    }
    return Promise.reject(wrapped)
  },
)

export default http
