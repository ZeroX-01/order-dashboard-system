<template>
  <div id="app">
    <nav class="navbar">
      <div class="nav-brand">订单数据看板系统</div>
      <div class="nav-links">
        <router-link to="/">数据看板</router-link>
        <router-link to="/orders">订单列表</router-link>
        <router-link to="/import">数据导入</router-link>
        <router-link to="/anomaly" class="nav-link-with-badge">
          异常分析中心
          <span v-if="pendingCount > 0" class="nav-red-dot">{{ pendingCount > 99 ? '99+' : pendingCount }}</span>
        </router-link>
      </div>
    </nav>
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { getPendingCount } from './api/anomaly'

const pendingCount = ref(0)
let timer = null

async function loadPendingCount() {
  try {
    const res = await getPendingCount()
    pendingCount.value = res.data.count || 0
  } catch (e) {
    // 静默失败
  }
}

onMounted(() => {
  loadPendingCount()
  // 每30秒刷新一次未处理异常数量
  timer = setInterval(loadPendingCount, 30000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style>
.nav-link-with-badge {
  position: relative;
  display: inline-flex;
  align-items: center;
}

.nav-red-dot {
  position: absolute;
  top: -2px;
  right: -8px;
  min-width: 18px;
  height: 18px;
  background: #ef4444;
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 4px;
  line-height: 1;
  border: 2px solid #16213e;
}
</style>
