<template>
  <div>
    <h2 style="margin-bottom: 20px;">订单列表</h2>

    <div class="card">
      <!-- Filters -->
      <div class="filter-bar">
        <select v-model="filters.status" @change="search">
          <option value="">全部状态</option>
          <option value="已完成">已完成</option>
          <option value="待发货">待发货</option>
          <option value="已发货">已发货</option>
          <option value="已取消">已取消</option>
        </select>
        <select v-model="filters.category" @change="search">
          <option value="">全部分类</option>
          <option value="电子产品">电子产品</option>
          <option value="服装鞋帽">服装鞋帽</option>
          <option value="食品饮料">食品饮料</option>
          <option value="家居用品">家居用品</option>
          <option value="图书音像">图书音像</option>
          <option value="运动户外">运动户外</option>
        </select>
        <input type="date" v-model="filters.startDate" @change="search" placeholder="开始日期" />
        <input type="date" v-model="filters.endDate" @change="search" placeholder="结束日期" />
        <button class="btn btn-outline btn-sm" @click="resetFilters">重置</button>
        <button class="btn btn-success btn-sm" @click="handleExport">导出 CSV</button>
      </div>

      <!-- Table -->
      <div v-if="loading" class="loading">加载中...</div>
      <table v-else class="data-table">
        <thead>
          <tr>
            <th>订单 ID</th>
            <th>用户名</th>
            <th>商品名称</th>
            <th>商品分类</th>
            <th>订单金额</th>
            <th>订单状态</th>
            <th>下单时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="order in orders" :key="order.orderId">
            <td>{{ order.orderId }}</td>
            <td>{{ order.userName }}</td>
            <td>{{ order.productName }}</td>
            <td>{{ order.category }}</td>
            <td>¥{{ formatAmount(order.amount) }}</td>
            <td><span :class="statusClass(order.status)">{{ order.status }}</span></td>
            <td>{{ formatTime(order.orderTime) }}</td>
          </tr>
          <tr v-if="orders.length === 0">
            <td colspan="7" style="text-align:center; color:#999; padding:32px;">暂无数据</td>
          </tr>
        </tbody>
      </table>

      <!-- Pagination -->
      <div class="pagination" v-if="totalPages > 1">
        <button :disabled="currentPage === 0" @click="goPage(0)">首页</button>
        <button :disabled="currentPage === 0" @click="goPage(currentPage - 1)">上一页</button>
        <span>第 {{ currentPage + 1 }} / {{ totalPages }} 页</span>
        <button :disabled="currentPage >= totalPages - 1" @click="goPage(currentPage + 1)">下一页</button>
        <button :disabled="currentPage >= totalPages - 1" @click="goPage(totalPages - 1)">末页</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getOrders, exportOrders } from '../api/order'

const orders = ref([])
const loading = ref(false)
const currentPage = ref(0)
const totalPages = ref(0)
const totalElements = ref(0)

const filters = ref({
  status: '',
  category: '',
  startDate: '',
  endDate: ''
})

function formatAmount(val) {
  if (val == null) return '-'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatTime(val) {
  if (!val) return '-'
  return val.replace('T', ' ')
}

function statusClass(status) {
  const map = {
    '已完成': 'badge badge-completed',
    '待发货': 'badge badge-pending',
    '已发货': 'badge badge-shipped',
    '已取消': 'badge badge-cancelled'
  }
  return map[status] || 'badge'
}

async function search() {
  loading.value = true
  try {
    const res = await getOrders({
      status: filters.value.status || undefined,
      category: filters.value.category || undefined,
      startDate: filters.value.startDate || undefined,
      endDate: filters.value.endDate || undefined,
      page: currentPage.value,
      size: 20
    })
    orders.value = res.data.content
    totalPages.value = res.data.totalPages
    totalElements.value = res.data.totalElements
  } catch (e) {
    console.error('查询失败', e)
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.value = { status: '', category: '', startDate: '', endDate: '' }
  currentPage.value = 0
  search()
}

function goPage(page) {
  currentPage.value = page
  search()
}

async function handleExport() {
  try {
    const res = await exportOrders()
    const blob = new Blob([res.data], { type: 'text/csv;charset=UTF-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'orders_export.csv'
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    console.error('导出失败', e)
  }
}

onMounted(() => {
  search()
})
</script>
