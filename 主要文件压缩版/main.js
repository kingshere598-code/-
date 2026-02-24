import { createApp } from 'vue'
import App from './App.vue'
import router from './router' // 稍后创建
import Antd from 'ant-design-vue'
import 'ant-design-vue/dist/reset.css' // Ant Design Vue 4.x 的默认样式重置

const app = createApp(App)

app.use(router)
app.use(Antd)
app.mount('#app')