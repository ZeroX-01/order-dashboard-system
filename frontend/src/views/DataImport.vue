<template>
  <div>
    <h2 style="margin-bottom: 20px;">数据导入</h2>

    <div class="card">
      <div class="card-title">上传 CSV 文件</div>
      <div
        class="upload-zone"
        @click="triggerFileInput"
        @dragover.prevent
        @drop.prevent="handleDrop"
      >
        <p style="font-size: 32px; margin-bottom: 8px;">📁</p>
        <p>点击选择文件或拖拽 CSV 文件到此处</p>
        <p style="font-size: 12px; color: #bbb; margin-top: 4px;">
          支持 .csv 格式，表头：订单ID,用户名,商品名称,商品分类,订单金额,订单状态,下单时间
        </p>
      </div>
      <input
        ref="fileInputRef"
        type="file"
        accept=".csv"
        style="display: none"
        @change="handleFileChange"
      />

      <div v-if="selectedFile" style="margin-bottom: 16px; font-size: 14px; color: #555;">
        已选择：{{ selectedFile.name }} ({{ formatFileSize(selectedFile.size) }})
      </div>

      <button
        class="btn btn-primary"
        :disabled="!selectedFile || uploading"
        @click="uploadFile"
      >
        {{ uploading ? '导入中...' : '开始导入' }}
      </button>

      <div v-if="message" :class="['alert', message.success ? 'alert-success' : 'alert-error']" style="margin-top: 16px;">
        {{ message.text }}
      </div>
    </div>

    <div class="card">
      <div class="card-title">快速生成模拟数据</div>
      <p style="font-size: 14px; color: #666; margin-bottom: 16px;">
        无需上传文件，系统将自动生成测试订单数据用于演示。
      </p>
      <div style="display: flex; gap: 12px; align-items: center;">
        <select v-model.number="mockCount" style="padding: 8px 12px; border: 1px solid #d9d9d9; border-radius: 6px; font-size: 14px;">
          <option :value="10">10 条</option>
          <option :value="50">50 条</option>
          <option :value="100">100 条</option>
          <option :value="200">200 条</option>
        </select>
        <button class="btn btn-success" :disabled="generating" @click="generateMock">
          {{ generating ? '生成中...' : '生成模拟数据' }}
        </button>
      </div>

      <div v-if="mockMessage" :class="['alert', mockMessage.success ? 'alert-success' : 'alert-error']" style="margin-top: 16px;">
        {{ mockMessage.text }}
      </div>
    </div>

    <div class="card">
      <div class="card-title">CSV 格式说明</div>
      <table class="data-table">
        <thead>
          <tr>
            <th>列名</th>
            <th>说明</th>
            <th>示例</th>
          </tr>
        </thead>
        <tbody>
          <tr><td>订单ID</td><td>唯一标识，重复会跳过</td><td>ORD001001</td></tr>
          <tr><td>用户名</td><td>下单用户</td><td>张三</td></tr>
          <tr><td>商品名称</td><td>商品名称</td><td>iPhone 15</td></tr>
          <tr><td>商品分类</td><td>分类名称</td><td>电子产品</td></tr>
          <tr><td>订单金额</td><td>数值，最多两位小数</td><td>6999.00</td></tr>
          <tr><td>订单状态</td><td>已完成/待发货/已发货/已取消</td><td>已完成</td></tr>
          <tr><td>下单时间</td><td>格式 yyyy-MM-dd HH:mm:ss</td><td>2025-06-15 14:30:00</td></tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { importOrders, generateMockData } from '../api/order'

const fileInputRef = ref(null)
const selectedFile = ref(null)
const uploading = ref(false)
const generating = ref(false)
const mockCount = ref(50)
const message = ref(null)
const mockMessage = ref(null)

function formatFileSize(bytes) {
  if (bytes < 1024) return bytes + ' B'
  return (bytes / 1024).toFixed(1) + ' KB'
}

function triggerFileInput() {
  fileInputRef.value?.click()
}

function handleFileChange(e) {
  const files = e.target.files
  if (files && files.length > 0) {
    selectedFile.value = files[0]
    message.value = null
  }
}

function handleDrop(e) {
  const files = e.dataTransfer.files
  if (files && files.length > 0) {
    selectedFile.value = files[0]
    message.value = null
  }
}

async function uploadFile() {
  if (!selectedFile.value) return
  uploading.value = true
  message.value = null
  try {
    const res = await importOrders(selectedFile.value)
    message.value = { success: true, text: res.data.message }
    selectedFile.value = null
    if (fileInputRef.value) fileInputRef.value.value = ''
  } catch (e) {
    const msg = e.response?.data?.message || '导入失败，请检查文件格式'
    message.value = { success: false, text: msg }
  } finally {
    uploading.value = false
  }
}

async function generateMock() {
  generating.value = true
  mockMessage.value = null
  try {
    const res = await generateMockData(mockCount.value)
    mockMessage.value = { success: true, text: res.data.message }
  } catch (e) {
    const msg = e.response?.data?.message || '生成失败'
    mockMessage.value = { success: false, text: msg }
  } finally {
    generating.value = false
  }
}
</script>
