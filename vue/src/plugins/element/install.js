import Vue from 'vue'
import Message from 'element-ui/lib/message'
import MessageBox from 'element-ui/lib/message-box'
import Notification from 'element-ui/lib/notification'
import 'element-ui/lib/theme-chalk/base.css'
import 'element-ui/lib/theme-chalk/icon.css'
import 'element-ui/lib/theme-chalk/message.css'
import 'element-ui/lib/theme-chalk/message-box.css'
import 'element-ui/lib/theme-chalk/notification.css'

let servicesInstalled = false

export default function installElement(components) {
  components.forEach(component => Vue.use(component, { size: 'small' }))

  if (servicesInstalled) return
  servicesInstalled = true
  Vue.prototype.$ELEMENT = { size: 'small' }
  Vue.prototype.$message = Message
  Vue.prototype.$confirm = MessageBox.confirm
  Vue.prototype.$notify = Notification
}
