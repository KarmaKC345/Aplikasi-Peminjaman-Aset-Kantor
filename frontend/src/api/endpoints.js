import { api, unwrap } from './client'

export const authApi = {
  login: (credentials) => api.post('/auth/login', credentials).then(unwrap),
  logout: () => api.post('/auth/logout'),
}

export const assetApi = {
  listAll: () => api.get('/assets').then(unwrap),
  listAvailable: () => api.get('/assets/available').then(unwrap),
  bookings: (id) => api.get(`/assets/${id}/bookings`).then(unwrap),
  create: (payload) => api.post('/assets', payload).then(unwrap),
  update: (id, payload) => api.put(`/assets/${id}`, payload).then(unwrap),
  remove: (id) => api.delete(`/assets/${id}`),
}

export const loanApi = {
  /** Tabel admin berhalaman: { status, q, page, size } → { items, page, size, totalItems, totalPages }. */
  search: ({ status = 'ALL', q = '', page = 0, size = 10 } = {}) =>
    api.get('/loans', { params: { status, q: q || undefined, page, size } }).then(unwrap),
  summary: () => api.get('/loans/summary').then(unwrap),
  listMine: () => api.get('/loans/my').then(unwrap),
  submit: (payload) => api.post('/loans', payload).then(unwrap),
  approve: (id, note) => api.patch(`/loans/${id}/approve`, { note }).then(unwrap),
  reject: (id, note) => api.patch(`/loans/${id}/reject`, { note }).then(unwrap),
  markReturned: (id) => api.patch(`/loans/${id}/return`).then(unwrap),
  cancel: (id) => api.patch(`/loans/${id}/cancel`).then(unwrap),
}
