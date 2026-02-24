import { createRouter, createWebHistory } from 'vue-router'
import Home from '../views/Home.vue'
import Admin from '../views/Admin.vue' // 引入我们即将创建的后台页面
import Notebook from '../views/Notebook.vue'

const routes = [
  { path: '/', name: 'Home', component: Home },
  { path: '/admin', name: 'Admin', component: Admin },
  { path: '/notebook/:type', name: 'Notebook', component: Notebook } // type 为 wrong 或 favorite
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router