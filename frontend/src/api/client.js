import axios from 'axios'
import { clearSession, loadSession } from '../lib/session'

export const api = axios.create({ baseURL: '/api', timeout: 15000 })

let onUnauthorized = () => {}

/** Dipasang oleh AuthProvider: apa yang dilakukan saat server menyatakan sesi tidak valid. */
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler
}

api.interceptors.request.use((config) => {
  const session = loadSession()
  if (session) {
    config.headers.Authorization = `Bearer ${session.token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const isLoginCall = error.config?.url?.endsWith('/auth/login')
    if (error.response?.status === 401 && !isLoginCall) {
      clearSession()
      onUnauthorized()
    }
    return Promise.reject(error)
  },
)

/** Mengambil `data` dari amplop ApiResponse. */
export const unwrap = (response) => response.data.data

/** Galat lintas-field dari backend dipetakan ke field form yang relevan. */
const FIELD_ALIASES = { returnDateNotBeforeBorrowDate: 'returnDate' }

/** Pesan galat yang aman ditampilkan, plus galat per-field bila ada. */
export function parseApiError(error) {
  const body = error?.response?.data
  if (body && typeof body === 'object' && 'message' in body) {
    const fieldErrors = Object.fromEntries(
      Object.entries(body.errors || {}).map(([k, v]) => [FIELD_ALIASES[k] || k, v]),
    )
    return { message: body.message || 'Terjadi kesalahan', fieldErrors }
  }
  if (error?.code === 'ECONNABORTED') {
    return { message: 'Server tidak merespons. Coba lagi.', fieldErrors: {} }
  }
  if (!error?.response) {
    return { message: 'Tidak dapat terhubung ke server. Pastikan backend berjalan.', fieldErrors: {} }
  }
  return { message: 'Terjadi kesalahan pada server', fieldErrors: {} }
}
