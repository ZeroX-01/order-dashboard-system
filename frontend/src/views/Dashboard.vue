<template>
  <div>
    <h2 style="margin-bottom: 20px;">数据看板</h2>

    <!-- Stats Cards -->
    <div class="stats-grid">
      <div class="stat-card primary">
        <div class="stat-value">{{ summary.totalOrders ?? '-' }}</div>
        <div class="stat-label">总订单数</div>
      </div>
      <div class="stat-card success">
        <div class="stat-value">¥{{ formatAmount(summary.totalSales) }}</div>
        <div class="stat-label">总销售额</div>
      </div>
      <div class="stat-card warning">
        <div class="stat-value">¥{{ formatAmount(summary.avgAmount) }}</div>
        <div class="stat-label">平均订单金额</div>
      </div>
    </div>

    <!-- Charts -->
    <div class="charts-row">
      <div class="card">
        <div class="card-title">各商品分类销售额</div>
        <div ref="categoryChartRef" class="chart-container"></div>
      </div>
      <div class="card">
        <div class="card-title">每日订单趋势</div>
        <div ref="dailyChartRef" class="chart-container"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getSummary, getCategoryStats, getDailyStats } from '../api/order'

const summary = ref({})
const categoryChartRef = ref(null)
const dailyChartRef = ref(null)
let categoryChart = null
let dailyChart = null

function formatAmount(val) {
  if (val == null) return '-'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadData() {
  try {
    const [summaryRes, catRes, dailyRes] = await Promise.all([
      getSummary(),
      getCategoryStats(),
      getDailyStats()
    ])
    summary.value = summaryRes.data
    renderCategoryChart(catRes.data)
    renderDailyChart(dailyRes.data)
  } catch (e) {
    console.error('加载数据失败', e)
  }
}

function renderCategoryChart(data) {
  if (!categoryChartRef.value) return
  if (!categoryChart) {
    categoryChart = echarts.init(categoryChartRef.value)
  }
  categoryChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: ¥{c}' },
    series: [{
      type: 'pie',
      radius: ['45%', '75%'],
      center: ['50%', '50%'],
      avoidLabelOverlap: false,
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: true, formatter: '{b}\n¥{c}' },
      data: data.map(d => ({ name: d.category, value: Number(d.totalSales) }))
    }]
  })
}

function renderDailyChart(data) {
  if (!dailyChartRef.value) return
  if (!dailyChart) {
    dailyChart = echarts.init(dailyChartRef.value)
  }
  dailyChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['销售额', '订单数'], bottom: 0 },
    grid: { left: 50, right: 20, top: 20, bottom: 40 },
    xAxis: {
      type: 'category',
      data: data.map(d => d.date),
      axisLabel: { rotate: 45, fontSize: 10 }
    },
    yAxis: [
      { type: 'value', name: '销售额 (¥)' },
      { type: 'value', name: '订单数' }
    ],
    series: [
      {
        name: '销售额',
        type: 'bar',
        data: data.map(d => Number(d.totalSales)),
        itemStyle: { color: '#4f46e5', borderRadius: [4, 4, 0, 0] }
      },
      {
        name: '订单数',
        type: 'line',
        yAxisIndex: 1,
        data: data.map(d => d.orderCount),
        itemStyle: { color: '#10b981' },
        smooth: true
      }
    ]
  })
}

function handleResize() {
  categoryChart?.resize()
  dailyChart?.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  categoryChart?.dispose()
  dailyChart?.dispose()
})
</script>
