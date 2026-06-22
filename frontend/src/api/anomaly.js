import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// ==================== 异常规则 ====================

export function getAnomalyRules() {
  return api.get('/anomaly/rules')
}

export function createAnomalyRule(data) {
  return api.post('/anomaly/rules', data)
}

export function updateAnomalyRule(id, data) {
  return api.put(`/anomaly/rules/${id}`, data)
}

export function toggleAnomalyRule(id, enabled) {
  return api.put(`/anomaly/rules/${id}/toggle`, null, { params: { enabled } })
}

export function deleteAnomalyRule(id) {
  return api.delete(`/anomaly/rules/${id}`)
}

// ==================== 异常检测 ====================

export function detectAnomalies(date) {
  return api.post('/anomaly/detect', null, { params: date ? { date } : {} })
}

// ==================== 异常记录 ====================

export function getAnomalyRecords(params) {
  return api.get('/anomaly/records', { params })
}

export function getAnomalyRecord(id) {
  return api.get(`/anomaly/records/${id}`)
}

export function handleAnomalyRecord(id, data) {
  return api.put(`/anomaly/records/${id}/handle`, data)
}

export function getPendingCount() {
  return api.get('/anomaly/pending-count')
}

// ==================== 统计图表 ====================

export function getAnomalySummary() {
  return api.get('/anomaly/stats/summary')
}

export function getAnomalyTrend(days = 30) {
  return api.get('/anomaly/stats/trend', { params: { days } })
}

export function getAnomalyTypeDistribution() {
  return api.get('/anomaly/stats/type-distribution')
}

export function getAnomalyEfficiency() {
  return api.get('/anomaly/stats/efficiency')
}
