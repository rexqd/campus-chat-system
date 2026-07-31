import Vue from 'vue'
import App from './App.vue'
import router from './router'
import '@/assets/global.css'
import { migrateLegacyUser } from '@/utils/session'

// 清理旧版本 JWT，并把非敏感用户资料迁移到当前浏览器会话。
migrateLegacyUser()

Vue.config.productionTip = false
Vue.prototype.$bus = new Vue();

new Vue({
  router,
  render: h => h(App)
}).$mount('#app')
