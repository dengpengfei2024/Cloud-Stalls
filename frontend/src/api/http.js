import axios from 'axios'
import { ElMessage } from 'element-plus'

const TOKEN_KEY = 'cs_token'
const USER_KEY = 'cs_user'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number') {
      if (body.code === 0) return body
      if (body.code === 10001 || body.code === 10002) {
        clearSession()
        if (window.location.pathname !== '/login') {
          window.location.href = `/login?redirect=${encodeURIComponent(window.location.pathname)}`
        }
      }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error?.response?.status
    if (status === 401) {
      clearSession()
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      ElMessage.error('登录已失效，请重新登录')
    } else {
      ElMessage.error(error?.message || '网络异常，请检查后端服务')
    }
    return Promise.reject(error)
  }
)

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => localStorage.setItem(TOKEN_KEY, token),
  clear: clearSession
}

export const userStore = {
  get() {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
    } catch (e) {
      return null
    }
  },
  set(user) {
    localStorage.setItem(USER_KEY, JSON.stringify(user || null))
  }
}

export function newIdempotencyKey(prefix = 'web') {
  const random = (crypto?.randomUUID?.() || `${Date.now()}-${Math.random()}`)
    .replace(/-/g, '')
    .slice(0, 20)
  return `${prefix}-${random}`
}

export function assetUrl(url) {
  if (!url) return ''
  if (/^https?:\/\//i.test(url)) return url
  return url
}

export function money(value) {
  if (value === null || value === undefined || value === '') return '0.00'
  const n = Number(value)
  return Number.isFinite(n) ? n.toFixed(2) : String(value)
}

export function shortTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function orderStatusText(status) {
  return {
    0: '待支付',
    1: '已支付',
    2: '已接单',
    3: '制作中',
    4: '待取餐',
    5: '已完成',
    6: '已取消',
    7: '退款中',
    8: '已退款'
  }[status] || '未知'
}

export function refundStatusText(status) {
  return {
    0: '待审核',
    1: '退款中',
    2: '已退款',
    3: '已驳回'
  }[status] || '未知'
}

export function sseOrder(orderNo, handlers = {}) {
  const controller = new AbortController()
  const token = tokenStore.get()
  fetch(`/api/v1/user/orders/${orderNo}/stream`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
    signal: controller.signal
  })
    .then(async (response) => {
      if (!response.ok || !response.body) {
        throw new Error(`SSE HTTP ${response.status}`)
      }
      const reader = response.body.getReader()
      const decoder = new TextDecoder('utf-8')
      let buffer = ''
      while (true) {
        const { value, done } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })
        const events = buffer.split('\n\n')
        buffer = events.pop() || ''
        for (const raw of events) {
          const lines = raw.split('\n')
          let event = 'message'
          let data = ''
          for (const line of lines) {
            if (line.startsWith('event:')) event = line.slice(6).trim()
            if (line.startsWith('data:')) data += line.slice(5).trim()
          }
          if (data) {
            handlers.onEvent?.(event, data)
          }
        }
      }
    })
    .catch((error) => {
      if (error.name !== 'AbortError') handlers.onError?.(error)
    })
  return () => controller.abort()
}

export default http