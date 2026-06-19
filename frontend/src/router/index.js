import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Dashboard',
    component: () => import('../views/Dashboard.vue')
  },
  {
    path: '/orders',
    name: 'OrderList',
    component: () => import('../views/OrderList.vue')
  },
  {
    path: '/import',
    name: 'DataImport',
    component: () => import('../views/DataImport.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
