import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
// 设计令牌 → Element 主题覆盖 → 基础样式（顺序不可颠倒，后引入的才生效）
import './styles/tokens.css'
import './styles/theme.css'
import './styles/base.css'
import './styles/layout.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import App from './App.vue'
import router from './router'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
