import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'

import App from './App.vue'
import router from './router'
import './style.css'

const app = createApp(App)
app.use(router)
app.use(ElementPlus)

// Wait for the initial (lazy) route to resolve before mounting.
// Otherwise a direct visit such as /targets renders an empty placeholder first
// and the out-in transition can leave the whole page blank.
router.isReady().then(() => app.mount('#app'))
