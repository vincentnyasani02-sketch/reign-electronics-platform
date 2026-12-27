import axios from 'axios'

function resolveApiBase() {
  if (import.meta.env.VITE_API_BASE_URL) return import.meta.env.VITE_API_BASE_URL
  const { protocol, hostname, port, origin } = window.location
  if (port === '5000' || origin.includes(':5000') || hostname.includes('trycloudflare') || hostname.includes('ngrok') || port === '80' || port === '443') {
    return `${origin}/api`
  }
  if (hostname === 'localhost' || hostname === '127.0.0.1') {
    return 'http://127.0.0.1:5000/api'
  }
  return `${protocol}//${hostname}:5000/api`
}

export const API_BASE_URL = resolveApiBase()

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
})

const PUBLIC_PATHS = [
  '/auth/login',
  '/auth/verify-2fa',
  '/auth/resend-2fa',
  '/auth/forgot-password',
  '/auth/reset-password',
  '/auth/admin-register',
]

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('reign_admin_token') || localStorage.getItem('smartstock_access')
  if (token && !PUBLIC_PATHS.some((p) => (config.url || '').includes(p))) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error?.response?.status === 401 && !PUBLIC_PATHS.some((p) => (error.config?.url || '').includes(p))) {
      clearAuthStorage()
      window.location.hash = '#/authentication/login'
    }
    return Promise.reject(error)
  },
)

export const clearAuthStorage = () => {
  localStorage.removeItem('reign_admin_token')
  localStorage.removeItem('reign_admin_user')
  localStorage.removeItem('smartstock_access')
  localStorage.removeItem('smartstock_refresh')
  localStorage.removeItem('smartstock_user')
}

export const logoutUser = () => {
  clearAuthStorage()
  window.location.hash = '#/authentication/login'
}

export const getApiError = (error) => {
  if (error?.response?.data) {
    const data = error.response.data
    if (typeof data === 'string') return data
    if (data.error) return data.error
    if (data.message) return data.message
    if (data.detail) return data.detail
  }
  return error?.message || 'Unable to reach Reign backend server.'
}

export default api
