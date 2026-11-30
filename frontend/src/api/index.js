import http from './http'

/* ---------------- 认证 ---------------- */
export const authApi = {
  sendCode: (phone) => http.post('/v1/auth/sms-code', { phone }),
  login: (phone, code) => http.post('/v1/auth/login', { phone, code }),
  logout: () => http.post('/v1/auth/logout'),
  me: () => http.get('/v1/auth/me'),
  updateProfile: (payload) => http.put('/v1/user/profile', payload),
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return http.post('/v1/common/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

/* ---------------- C 端 ---------------- */
export const marketApi = {
  page: (params) => http.get('/v1/user/markets', { params }),
  detail: (id) => http.get(`/v1/user/markets/${id}`)
}

export const stallApi = {
  page: (params) => http.get('/v1/user/stalls', { params }),
  detail: (id) => http.get(`/v1/user/stalls/${id}`),
  trace: (id) => http.get(`/v1/user/stalls/${id}/trace`),
  products: (id) => http.get(`/v1/user/stalls/${id}/products`),
  slots: (id, date) => http.get(`/v1/user/stalls/${id}/slots`, { params: { date } })
}

export const productApi = {
  search: (params) => http.get('/v1/user/search', { params }),
  detail: (id) => http.get(`/v1/user/products/${id}`)
}

export const orderApi = {
  create: (payload, idemKey) =>
    http.post('/v1/user/orders', payload, { headers: { 'Idempotency-Key': idemKey } }),
  page: (params) => http.get('/v1/user/orders', { params }),
  detail: (orderNo) => http.get(`/v1/user/orders/${orderNo}`),
  pay: (orderNo) => http.post(`/v1/user/orders/${orderNo}/pay`),
  mockSuccess: (orderNo) => http.post(`/v1/open/pay/mock-success/${orderNo}`),
  cancel: (orderNo, reason) => http.post(`/v1/user/orders/${orderNo}/cancel`, { reason }),
  refund: (orderNo, reason) => http.post(`/v1/user/orders/${orderNo}/refund`, { reason })
}

export const refundApi = {
  mine: (params) => http.get('/v1/user/refunds', { params }),
  cancel: (id) => http.post(`/v1/user/refunds/${id}/cancel`),
  myFlows: (params) => http.get('/v1/user/finance/flows', { params }),
  merchantPage: (params) => http.get('/v1/merchant/refunds', { params }),
  merchantApprove: (id, remark) => http.post(`/v1/merchant/refunds/${id}/approve`, { remark }),
  merchantReject: (id, remark) => http.post(`/v1/merchant/refunds/${id}/reject`, { remark }),
  merchantSummary: () => http.get('/v1/merchant/finance/summary'),
  merchantFlows: (params) => http.get('/v1/merchant/finance/flows', { params }),
  adminPage: (params) => http.get('/v1/admin/refunds', { params }),
  adminApprove: (id, remark) => http.post(`/v1/admin/refunds/${id}/approve`, { remark }),
  adminReject: (id, remark) => http.post(`/v1/admin/refunds/${id}/reject`, { remark }),
  adminSummary: () => http.get('/v1/admin/finance/summary'),
  adminFlows: (params) => http.get('/v1/admin/finance/flows', { params }),
  txStatus: () => http.get('/v1/admin/finance/tx-status')
}

export const couponApi = {
  available: (params) => http.get('/v1/user/coupons/available', { params }),
  mine: (params) => http.get('/v1/user/coupons', { params }),
  receive: (id) => http.post(`/v1/user/coupons/${id}/receive`),
  merchantList: () => http.get('/v1/merchant/coupons'),
  merchantCreate: (payload) => http.post('/v1/merchant/coupons', payload),
  merchantStatus: (id, status) => http.put(`/v1/merchant/coupons/${id}/status`, null, { params: { status } })
}

export const postApi = {
  feed: (params) => http.get('/v1/user/posts', { params }),
  mine: (params) => http.get('/v1/user/posts/mine', { params }),
  publish: (payload) => http.post('/v1/user/posts', payload),
  like: (id) => http.post(`/v1/user/posts/${id}/like`),
  unlike: (id) => http.delete(`/v1/user/posts/${id}/like`),
  adminPage: (params) => http.get('/v1/admin/posts', { params }),
  audit: (id, status, remark) => http.post(`/v1/admin/posts/${id}/audit`, { status, remark })
}

export const followApi = {
  list: () => http.get('/v1/user/follows'),
  follow: (stallId) => http.post('/v1/user/follows', { stallId }),
  unfollow: (stallId) => http.delete(`/v1/user/follows/${stallId}`)
}

export const contentApi = {
  activities: (params) => http.get('/v1/user/activities', { params }),
  hotRank: (params) => http.get('/v1/user/rank/hot', { params }),
  dict: (type) => http.get(`/v1/common/dict/${type}`),
  merchantActivities: () => http.get('/v1/merchant/activities'),
  merchantCreateActivity: (payload) => http.post('/v1/merchant/activities', payload)
}

/* ---------------- 商户端 ---------------- */
export const merchantApi = {
  stall: () => http.get('/v1/merchant/stall'),
  updateStall: (payload) => http.put('/v1/merchant/stall', payload),
  certificates: () => http.get('/v1/merchant/stall/certificates'),
  saveCertificate: (payload) => http.post('/v1/merchant/stall/certificates', payload),
  attendanceCalendar: (month) => http.get('/v1/merchant/attendance/calendar', { params: { month } }),
  checkIn: () => http.post('/v1/merchant/attendance/check-in'),
  leave: (date) => http.post('/v1/merchant/attendance/leave', { date }),
  subscription: () => http.get('/v1/merchant/subscription'),
  purchase: (payload) => http.post('/v1/merchant/subscription/purchase', payload),
  apply: (payload) => http.post('/v1/merchant/apply', payload),
  applyStatus: () => http.get('/v1/merchant/apply/status'),
  products: (params) => http.get('/v1/merchant/products', { params }),
  createProduct: (payload) => http.post('/v1/merchant/products', payload),
  updateProduct: (id, payload) => http.put(`/v1/merchant/products/${id}`, payload),
  productStatus: (id, status) => http.patch(`/v1/merchant/products/${id}/status`, { status }),
  deleteProduct: (id) => http.delete(`/v1/merchant/products/${id}`),
  slots: (params) => http.get('/v1/merchant/slots', { params }),
  createSlot: (payload) => http.post('/v1/merchant/slots', payload),
  updateSlot: (id, payload) => http.put(`/v1/merchant/slots/${id}`, payload),
  orders: (params) => http.get('/v1/merchant/orders', { params }),
  orderDetail: (orderNo) => http.get(`/v1/merchant/orders/${orderNo}`),
  orderAction: (orderNo, action) => http.post(`/v1/merchant/orders/${orderNo}/${action}`),
  rejectOrder: (orderNo, reason) => http.post(`/v1/merchant/orders/${orderNo}/reject`, { reason }),
  statisticsRevenue: (params) => http.get('/v1/merchant/statistics/revenue', { params }),
  statisticsProducts: (params) => http.get('/v1/merchant/statistics/products', { params })
}

/* ---------------- 管理端 ---------------- */
export const adminApi = {
  dashboard: (params) => http.get('/v1/admin/dashboard/overview', { params }),
  traffic: (params) => http.get('/v1/admin/dashboard/traffic', { params }),
  stallRank: (params) => http.get('/v1/admin/dashboard/stalls/rank', { params }),
  markets: (params) => http.get('/v1/admin/markets', { params }),
  createMarket: (payload) => http.post('/v1/admin/markets', payload),
  updateMarket: (id, payload) => http.put(`/v1/admin/markets/${id}`, payload),
  zones: (id) => http.get(`/v1/admin/markets/${id}/zones`),
  createZone: (id, payload) => http.post(`/v1/admin/markets/${id}/zones`, payload),
  stalls: (params) => http.get('/v1/admin/stalls', { params }),
  stallDetail: (id) => http.get(`/v1/admin/stalls/${id}`),
  createStall: (payload) => http.post('/v1/admin/stalls', payload),
  updateStall: (id, payload) => http.put(`/v1/admin/stalls/${id}`, payload),
  stallStatus: (id, status) => http.patch(`/v1/admin/stalls/${id}/status`, { status }),
  audits: (params) => http.get('/v1/admin/stalls/audits', { params }),
  auditDetail: (id) => http.get(`/v1/admin/stalls/audits/${id}`),
  approveAudit: (id, payload) => http.post(`/v1/admin/stalls/audits/${id}/approve`, payload),
  rejectAudit: (id, payload) => http.post(`/v1/admin/stalls/audits/${id}/reject`, payload),
  certificates: (id) => http.get(`/v1/admin/stalls/${id}/certificates`),
  saveCertificate: (id, payload) => http.post(`/v1/admin/stalls/${id}/certificates`, payload),
  package: (id, payload) => http.put(`/v1/admin/stalls/${id}/package`, payload),
  posts: (params) => http.get('/v1/admin/posts', { params }),
  auditPost: (id, status, remark) => http.post(`/v1/admin/posts/${id}/audit`, { status, remark }),
  creditRules: () => http.get('/v1/admin/credit/rules'),
  updateCreditRule: (id, payload) => http.put(`/v1/admin/credit/rules/${id}`, payload),
  creditRecords: (params) => http.get('/v1/admin/credit/records', { params }),
  creditAdjust: (payload) => http.post('/v1/admin/credit/adjust', payload),
  searchStatus: () => http.get('/v1/admin/search/status'),
  reindex: () => http.post('/v1/admin/search/reindex')
}

/* ---------------- 运维端 ---------------- */
export const opsApi = {
  metrics: (params) => http.get('/v1/admin/ops/metrics', { params }),
  slowSql: (params) => http.get('/v1/admin/ops/slow-sql', { params }),
  analyzeSql: (id) => http.post(`/v1/admin/ops/slow-sql/${id}/analyze`),
  alerts: (params) => http.get('/v1/admin/ops/alerts', { params }),
  ackAlert: (id) => http.post(`/v1/admin/ops/alerts/${id}/ack`),
  reports: () => http.get('/v1/admin/ops/reports'),
  knowledge: () => http.get('/v1/admin/ops/knowledge'),
  queryKnowledge: (question) => http.post('/v1/admin/ops/knowledge/query', { question })
}