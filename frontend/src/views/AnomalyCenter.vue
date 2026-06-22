<template>
  <div>
    <h2 style="margin-bottom: 20px;">异常分析中心</h2>

    <!-- Tab Navigation -->
    <div class="tab-bar">
      <button :class="['tab-btn', activeTab === 'overview' ? 'active' : '']" @click="activeTab = 'overview'">概览分析</button>
      <button :class="['tab-btn', activeTab === 'records' ? 'active' : '']" @click="activeTab = 'records'">
        异常记录
        <span v-if="summary.pendingCount > 0" class="tab-badge">{{ summary.pendingCount }}</span>
      </button>
      <button :class="['tab-btn', activeTab === 'rules' ? 'active' : '']" @click="activeTab = 'rules'">规则配置</button>
    </div>

    <!-- ==================== 概览分析 Tab ==================== -->
    <div v-if="activeTab === 'overview'">
      <!-- 手动检测按钮 -->
      <div style="margin-bottom: 16px; display: flex; gap: 12px; align-items: center;">
        <button class="btn btn-primary" @click="runDetect" :disabled="detecting">
          {{ detecting ? '检测中...' : '立即检测异常' }}
        </button>
        <span style="font-size: 13px; color: #888;">点击检测昨天的订单数据（系统每天凌晨2点自动检测）</span>
        <span v-if="detectMsg" :class="['alert', detectMsg.success ? 'alert-success' : 'alert-error']"
              style="margin-bottom:0; padding: 6px 14px; font-size:13px;">{{ detectMsg.message }}</span>
      </div>

      <!-- 统计卡片 -->
      <div class="stats-grid">
        <div class="stat-card" style="border-left: 4px solid #ef4444;">
          <div class="stat-value" style="color: #ef4444;">{{ summary.totalAnomalies ?? '-' }}</div>
          <div class="stat-label">异常总数</div>
        </div>
        <div class="stat-card" style="border-left: 4px solid #f59e0b;">
          <div class="stat-value" style="color: #f59e0b;">{{ summary.pendingCount ?? '-' }}</div>
          <div class="stat-label">未处理异常</div>
        </div>
        <div class="stat-card" style="border-left: 4px solid #10b981;">
          <div class="stat-value" style="color: #10b981;">{{ summary.handleRate ?? '-' }}%</div>
          <div class="stat-label">处理率</div>
        </div>
        <div class="stat-card" style="border-left: 4px solid #4f46e5;">
          <div class="stat-value" style="color: #4f46e5;">{{ summary.avgHandleHours ?? '-' }}h</div>
          <div class="stat-label">平均处理时长</div>
        </div>
      </div>

      <!-- 图表区域 -->
      <div class="charts-row">
        <div class="card">
          <div class="card-title">异常趋势（近30天）</div>
          <div ref="trendChartRef" class="chart-container"></div>
        </div>
        <div class="card">
          <div class="card-title">异常类型分布</div>
          <div ref="typeChartRef" class="chart-container"></div>
        </div>
      </div>
      <div class="card">
        <div class="card-title">异常处理效率（近7天新增 vs 已处理）</div>
        <div ref="effChartRef" class="chart-container"></div>
      </div>
    </div>

    <!-- ==================== 异常记录 Tab ==================== -->
    <div v-if="activeTab === 'records'">
      <!-- 筛选栏 -->
      <div class="card" style="padding: 16px; margin-bottom: 16px;">
        <div class="filter-bar">
          <select v-model="recordFilter.status">
            <option value="">全部状态</option>
            <option value="PENDING">未处理</option>
            <option value="HANDLED">已处理</option>
            <option value="IGNORED">已忽略</option>
          </select>
          <select v-model="recordFilter.anomalyType">
            <option value="">全部类型</option>
            <option value="ORDER_COUNT">订单量异常波动</option>
            <option value="SALES">销售额异常波动</option>
            <option value="CONVERSION_RATE">支付转化率异常</option>
            <option value="NEW_CUSTOMER">新增客户异常下降</option>
          </select>
          <input type="date" v-model="recordFilter.startDate" placeholder="开始日期">
          <input type="date" v-model="recordFilter.endDate" placeholder="结束日期">
          <button class="btn btn-primary btn-sm" @click="loadRecords(0)">查询</button>
          <button class="btn btn-outline btn-sm" @click="resetFilter">重置</button>
        </div>
      </div>

      <!-- 记录列表 -->
      <div class="card">
        <table class="data-table">
          <thead>
            <tr>
              <th>异常类型</th>
              <th>异常指标</th>
              <th>异常值</th>
              <th>基准值</th>
              <th>偏差</th>
              <th>检测日期</th>
              <th>检测时间</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="record in records" :key="record.id">
              <td>{{ record.anomalyTypeName }}</td>
              <td>{{ record.metricName }}</td>
              <td style="color: #ef4444; font-weight: 600;">{{ formatMetricValue(record) }}</td>
              <td>{{ formatBaselineValue(record) }}</td>
              <td>
                <span :style="{ color: record.deviationPercent < 0 ? '#ef4444' : '#f59e0b' }">
                  {{ record.deviationPercent > 0 ? '+' : '' }}{{ record.deviationPercent }}%
                </span>
              </td>
              <td>{{ record.relatedDate }}</td>
              <td>{{ formatDateTime(record.detectTime) }}</td>
              <td>
                <span :class="['badge', statusBadgeClass(record.status)]">{{ statusText(record.status) }}</span>
              </td>
              <td>
                <button class="btn btn-sm btn-outline" @click="showDetail(record)">详情</button>
                <button v-if="record.status === 'PENDING'" class="btn btn-sm btn-primary" style="margin-left:6px"
                        @click="showHandle(record)">处理</button>
              </td>
            </tr>
            <tr v-if="records.length === 0">
              <td colspan="9" style="text-align:center; color:#888; padding: 32px;">暂无异常记录</td>
            </tr>
          </tbody>
        </table>
        <!-- 分页 -->
        <div class="pagination" v-if="totalPages > 1">
          <button @click="loadRecords(0)" :disabled="currentPage === 0">首页</button>
          <button @click="loadRecords(currentPage - 1)" :disabled="currentPage === 0">上一页</button>
          <span>第 {{ currentPage + 1 }} / {{ totalPages }} 页</span>
          <button @click="loadRecords(currentPage + 1)" :disabled="currentPage >= totalPages - 1">下一页</button>
          <button @click="loadRecords(totalPages - 1)" :disabled="currentPage >= totalPages - 1">末页</button>
        </div>
      </div>
    </div>

    <!-- ==================== 规则配置 Tab ==================== -->
    <div v-if="activeTab === 'rules'">
      <div class="card">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
          <div class="card-title" style="border:none; margin-bottom:0; padding-bottom:0;">检测规则列表</div>
        </div>
        <table class="data-table">
          <thead>
            <tr>
              <th>规则名称</th>
              <th>规则类型</th>
              <th>阈值</th>
              <th>基准天数</th>
              <th>描述</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="rule in rules" :key="rule.id">
              <td style="font-weight: 500;">{{ rule.ruleName }}</td>
              <td>{{ ruleTypeText(rule.ruleType) }}</td>
              <td>{{ formatThreshold(rule) }}</td>
              <td>{{ rule.baselineDays }}天</td>
              <td style="max-width: 300px; font-size:13px; color:#666;">{{ rule.description }}</td>
              <td>
                <span :class="['badge', rule.enabled ? 'badge-completed' : 'badge-cancelled']">
                  {{ rule.enabled ? '已启用' : '已停用' }}
                </span>
              </td>
              <td>
                <button class="btn btn-sm btn-outline" @click="editRule(rule)">编辑</button>
                <button class="btn btn-sm" :class="rule.enabled ? '' : 'btn-success'"
                        :style="rule.enabled ? 'margin-left:6px; background:#f59e0b; color:#fff;' : 'margin-left:6px;'"
                        @click="toggleRule(rule)">
                  {{ rule.enabled ? '停用' : '启用' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 异常详情弹窗 -->
    <div v-if="detailVisible" class="modal-overlay" @click.self="detailVisible = false">
      <div class="modal-content">
        <div class="modal-header">
          <h3>异常详情</h3>
          <button class="modal-close" @click="detailVisible = false">&times;</button>
        </div>
        <div class="modal-body" v-if="currentRecord">
          <div class="detail-row"><span class="detail-label">异常类型：</span><span>{{ currentRecord.anomalyTypeName }}</span></div>
          <div class="detail-row"><span class="detail-label">异常指标：</span><span>{{ currentRecord.metricName }}</span></div>
          <div class="detail-row"><span class="detail-label">异常值：</span><span style="color:#ef4444; font-weight:600;">{{ formatMetricValue(currentRecord) }}</span></div>
          <div class="detail-row"><span class="detail-label">基准值：</span><span>{{ formatBaselineValue(currentRecord) }}</span></div>
          <div class="detail-row"><span class="detail-label">偏差幅度：</span>
            <span :style="{color: currentRecord.deviationPercent < 0 ? '#ef4444' : '#f59e0b', fontWeight:600}">
              {{ currentRecord.deviationPercent > 0 ? '+' : '' }}{{ currentRecord.deviationPercent }}%
            </span>
          </div>
          <div class="detail-row"><span class="detail-label">异常描述：</span><span>{{ currentRecord.description }}</span></div>
          <div class="detail-row"><span class="detail-label">检测日期：</span><span>{{ currentRecord.relatedDate }}</span></div>
          <div class="detail-row"><span class="detail-label">检测时间：</span><span>{{ formatDateTime(currentRecord.detectTime) }}</span></div>
          <div class="detail-row"><span class="detail-label">当前状态：</span>
            <span :class="['badge', statusBadgeClass(currentRecord.status)]">{{ statusText(currentRecord.status) }}</span>
          </div>
          <div class="detail-row" v-if="currentRecord.handleTime">
            <span class="detail-label">处理时间：</span><span>{{ formatDateTime(currentRecord.handleTime) }}</span>
          </div>
          <div class="detail-row" v-if="currentRecord.handleNote">
            <span class="detail-label">处理备注：</span><span>{{ currentRecord.handleNote }}</span>
          </div>
          <div v-if="currentRecord.status === 'PENDING'" style="margin-top:16px;">
            <label style="font-size:13px; color:#666; display:block; margin-bottom:6px;">处理备注：</label>
            <textarea v-model="handleNote" class="form-textarea" placeholder="请输入处理备注（选填）"></textarea>
            <div style="margin-top:12px; display:flex; gap:8px;">
              <button class="btn btn-success" @click="doHandle('HANDLED')">标记已处理</button>
              <button class="btn btn-outline" @click="doHandle('IGNORED')">标记已忽略</button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 规则编辑弹窗 -->
    <div v-if="ruleFormVisible" class="modal-overlay" @click.self="ruleFormVisible = false">
      <div class="modal-content" style="max-width: 520px;">
        <div class="modal-header">
          <h3>{{ editingRule.id ? '编辑规则' : '新增规则' }}</h3>
          <button class="modal-close" @click="ruleFormVisible = false">&times;</button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>规则类型</label>
            <select v-model="editingRule.ruleType" :disabled="!!editingRule.id">
              <option value="ORDER_COUNT">订单量异常波动</option>
              <option value="SALES">销售额异常波动</option>
              <option value="CONVERSION_RATE">支付转化率异常</option>
              <option value="NEW_CUSTOMER">新增客户异常下降</option>
            </select>
          </div>
          <div class="form-group">
            <label>规则名称</label>
            <input type="text" v-model="editingRule.ruleName" placeholder="请输入规则名称">
          </div>
          <div class="form-group">
            <label>阈值（百分比）</label>
            <input type="number" v-model.number="editingRule.thresholdValue" step="0.01" placeholder="例如：30表示±30%">
          </div>
          <div class="form-group">
            <label>基准天数</label>
            <input type="number" v-model.number="editingRule.baselineDays" min="1" max="30" placeholder="历史对比天数，默认7天">
          </div>
          <div class="form-group">
            <label>描述</label>
            <textarea v-model="editingRule.description" class="form-textarea" placeholder="规则说明"></textarea>
          </div>
          <div class="form-group">
            <label><input type="checkbox" v-model="editingRule.enabled"> 启用该规则</label>
          </div>
          <div style="text-align:right; margin-top:16px; display:flex; gap:8px; justify-content:flex-end;">
            <button class="btn btn-outline" @click="ruleFormVisible = false">取消</button>
            <button class="btn btn-primary" @click="saveRule">保存</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import * as echarts from 'echarts'
import {
  getAnomalyRecords, getAnomalyRules, getAnomalySummary, getAnomalyTrend,
  getAnomalyTypeDistribution, getAnomalyEfficiency, detectAnomalies,
  toggleAnomalyRule, updateAnomalyRule, handleAnomalyRecord
} from '../api/anomaly'

const activeTab = ref('overview')

// ========== 概览数据 ==========
const summary = ref({})
const trendChartRef = ref(null)
const typeChartRef = ref(null)
const effChartRef = ref(null)
let trendChart = null
let typeChart = null
let effChart = null
const detecting = ref(false)
const detectMsg = ref(null)

// ========== 异常记录 ==========
const records = ref([])
const recordFilter = ref({ status: '', anomalyType: '', startDate: '', endDate: '' })
const currentPage = ref(0)
const totalPages = ref(0)
const pageSize = ref(10)

// ========== 规则配置 ==========
const rules = ref([])
const ruleFormVisible = ref(false)
const editingRule = ref({})

// ========== 详情/处理弹窗 ==========
const detailVisible = ref(false)
const currentRecord = ref(null)
const handleNote = ref('')

// ========== 加载概览数据 ==========
async function loadOverview() {
  try {
    const [sumRes, trendRes, typeRes, effRes] = await Promise.all([
      getAnomalySummary(),
      getAnomalyTrend(30),
      getAnomalyTypeDistribution(),
      getAnomalyEfficiency()
    ])
    summary.value = sumRes.data
    await nextTick()
    renderTrendChart(trendRes.data)
    renderTypeChart(typeRes.data)
    renderEffChart(effRes.data)
  } catch (e) {
    console.error('加载概览数据失败', e)
  }
}

// ========== 图表渲染 ==========
const typeColors = ['#ef4444', '#f59e0b', '#4f46e5', '#10b981', '#8b5cf6', '#ec4899']

function renderTrendChart(data) {
  if (!trendChartRef.value) return
  if (!trendChart) trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 40 },
    xAxis: { type: 'category', data: data.map(d => d.date), axisLabel: { rotate: 45, fontSize: 10 } },
    yAxis: { type: 'value', name: '异常数' },
    series: [{
      name: '异常数',
      type: 'line',
      data: data.map(d => d.count),
      smooth: true,
      itemStyle: { color: '#ef4444' },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(239,68,68,0.25)' },
        { offset: 1, color: 'rgba(239,68,68,0.02)' }
      ])}
    }]
  })
}

function renderTypeChart(data) {
  if (!typeChartRef.value) return
  if (!typeChart) typeChart = echarts.init(typeChartRef.value)
  const chartData = data.length > 0
    ? data.map((d, i) => ({ name: d.typeName, value: d.count, itemStyle: { color: typeColors[i % typeColors.length] } }))
    : [{ name: '暂无数据', value: 1, itemStyle: { color: '#d9d9d9' } }]
  typeChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, textStyle: { fontSize: 12 } },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '45%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { formatter: '{b}\n{c}条' },
      data: chartData
    }]
  })
}

function renderEffChart(data) {
  if (!effChartRef.value) return
  if (!effChart) effChart = echarts.init(effChartRef.value)
  const daily = data.dailyTrend || []
  effChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增异常', '已处理'], bottom: 0 },
    grid: { left: 40, right: 40, top: 20, bottom: 40 },
    xAxis: { type: 'category', data: daily.map(d => d.date), axisLabel: { rotate: 30, fontSize: 10 } },
    yAxis: [
      { type: 'value', name: '数量' }
    ],
    series: [
      {
        name: '新增异常',
        type: 'bar',
        data: daily.map(d => d.newCount),
        itemStyle: { color: '#ef4444', borderRadius: [4, 4, 0, 0] }
      },
      {
        name: '已处理',
        type: 'bar',
        data: daily.map(d => d.handledCount),
        itemStyle: { color: '#10b981', borderRadius: [4, 4, 0, 0] }
      }
    ]
  })
}

// ========== 异常记录 ==========
async function loadRecords(page = 0) {
  try {
    const params = { page, size: pageSize.value, ...recordFilter.value }
    Object.keys(params).forEach(k => (params[k] === '' || params[k] == null) && delete params[k])
    const res = await getAnomalyRecords(params)
    records.value = res.data.content
    totalPages.value = res.data.totalPages
    currentPage.value = res.data.currentPage
  } catch (e) {
    console.error('加载异常记录失败', e)
  }
}

function resetFilter() {
  recordFilter.value = { status: '', anomalyType: '', startDate: '', endDate: '' }
  loadRecords(0)
}

function showDetail(record) {
  currentRecord.value = { ...record }
  handleNote.value = ''
  detailVisible.value = true
}

function showHandle(record) {
  currentRecord.value = { ...record }
  handleNote.value = ''
  detailVisible.value = true
}

async function doHandle(status) {
  try {
    await handleAnomalyRecord(currentRecord.value.id, { status, note: handleNote.value })
    detailVisible.value = false
    await Promise.all([loadRecords(currentPage.value), loadOverview(), loadRules()])
  } catch (e) {
    alert('操作失败：' + (e.response?.data?.message || e.message))
  }
}

// ========== 规则管理 ==========
async function loadRules() {
  try {
    const res = await getAnomalyRules()
    rules.value = res.data
  } catch (e) {
    console.error('加载规则失败', e)
  }
}

function editRule(rule) {
  editingRule.value = { ...rule }
  ruleFormVisible.value = true
}

async function toggleRule(rule) {
  try {
    await toggleAnomalyRule(rule.id, !rule.enabled)
    await loadRules()
  } catch (e) {
    alert('操作失败')
  }
}

async function saveRule() {
  try {
    await updateAnomalyRule(editingRule.value.id, editingRule.value)
    ruleFormVisible.value = false
    await loadRules()
  } catch (e) {
    alert('保存失败：' + (e.response?.data?.message || e.message))
  }
}

// ========== 手动检测 ==========
async function runDetect() {
  detecting.value = true
  detectMsg.value = null
  try {
    const res = await detectAnomalies()
    detectMsg.value = { success: true, message: res.data.message }
    await Promise.all([loadOverview(), loadRecords(0), loadRules()])
  } catch (e) {
    detectMsg.value = { success: false, message: '检测失败：' + (e.response?.data?.message || e.message) }
  } finally {
    detecting.value = false
    setTimeout(() => { detectMsg.value = null }, 5000)
  }
}

// ========== 工具函数 ==========
function statusText(s) {
  return { PENDING: '未处理', HANDLED: '已处理', IGNORED: '已忽略' }[s] || s
}
function statusBadgeClass(s) {
  return { PENDING: 'badge-pending', HANDLED: 'badge-completed', IGNORED: 'badge-cancelled' }[s] || 'badge-pending'
}
function ruleTypeText(t) {
  return { ORDER_COUNT: '订单量波动', SALES: '销售额波动', CONVERSION_RATE: '转化率异常', NEW_CUSTOMER: '新客户下降' }[t] || t
}
function formatMetricValue(r) {
  if (r.anomalyType === 'CONVERSION_RATE') return r.anomalyValue + '%'
  if (r.anomalyType === 'SALES') return '¥' + Number(r.anomalyValue).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
  if (r.anomalyType === 'NEW_CUSTOMER') return r.anomalyValue + '人'
  return r.anomalyValue + '单'
}
function formatBaselineValue(r) {
  if (r.anomalyType === 'CONVERSION_RATE') return '阈值: ' + r.baselineValue + '%'
  if (r.anomalyType === 'SALES') return '¥' + Number(r.baselineValue).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
  if (r.anomalyType === 'NEW_CUSTOMER') return '均值: ' + Math.round(r.baselineValue) + '人'
  return '均值: ' + Math.round(r.baselineValue) + '单'
}
function formatThreshold(rule) {
  if (rule.ruleType === 'CONVERSION_RATE') return '低于 ' + rule.thresholdValue + '%'
  if (rule.ruleType === 'NEW_CUSTOMER') return '下降超过 ' + rule.thresholdValue + '%'
  return '±' + rule.thresholdValue + '%'
}
function formatDateTime(dt) {
  if (!dt) return '-'
  return dt.replace('T', ' ').substring(0, 16)
}

function handleResize() {
  trendChart?.resize()
  typeChart?.resize()
  effChart?.resize()
}

// 切换Tab时重新加载数据
watch(activeTab, (tab) => {
  if (tab === 'overview') loadOverview()
  if (tab === 'records') loadRecords(0)
  if (tab === 'rules') loadRules()
})

onMounted(() => {
  loadOverview()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  typeChart?.dispose()
  effChart?.dispose()
})
</script>
