<template>
  <div id="app">
    <nav class="navbar">
      <div class="nav-brand">订单数据看板系统</div>
      <div class="nav-links">
        <router-link to="/">数据看板</router-link>
        <router-link to="/orders">订单列表</router-link>
        <router-link to="/import">数据导入</router-link>
      </div>
    </nav>
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
</script>
