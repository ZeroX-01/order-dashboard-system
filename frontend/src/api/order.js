import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

export function getOrders(params) {
  return api.get('/orders', { params })
}

export function importOrders(file) {
  const formData = new FormData()
  formData.append('file', file)
  return api.post('/orders/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function generateMockData(count = 50) {
  return api.post('/orders/mock', null, { params: { count } })
}

export function getSummary() {
  return api.get('/orders/stats/summary')
}

export function getCategoryStats() {
  return api.get('/orders/stats/category')
}

export function getDailyStats() {
  return api.get('/orders/stats/daily')
}

export function exportOrders() {
  return api.get('/orders/export', { responseType: 'blob' })
}
