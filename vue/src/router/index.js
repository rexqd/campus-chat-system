import Vue from 'vue'
import VueRouter from 'vue-router'
import { readUser, writeUser } from '@/utils/session'
import { API_BASE_URL } from '@/utils/config'

const loadView = (loadElement, loadComponent) => () => Promise.all([
  loadElement(),
  loadComponent()
]).then(([, component]) => component)

const Home = loadView(() => import('@/plugins/element/home'), () => import('@/views/Home.vue'))
const Login = loadView(() => import('@/plugins/element/auth'), () => import('@/views/Login.vue'))
const User = loadView(() => import('@/plugins/element/user'), () => import('@/views/User.vue'))
const Layout = loadView(() => import('@/plugins/element/layout'), () => import('@/views/Layout.vue'))
const Register = loadView(() => import('@/plugins/element/auth'), () => import('@/views/Register.vue'))
const ImSingle = loadView(() => import('@/plugins/element/chat-single'), () => import('@/views/ImSingle.vue'))
const ImGroup = loadView(() => import('@/plugins/element/chat-group'), () => import('@/views/ImGoup.vue'))
const Person = loadView(() => import('@/plugins/element/person'), () => import('@/views/Person.vue'))
const Notice = loadView(() => import('@/plugins/element/notice'), () => import('@/views/Notice.vue'))
const Password = loadView(() => import('@/plugins/element/auth'), () => import('@/views/Password.vue'))
const CreateGroup = loadView(() => import('@/plugins/element/create-group'), () => import('@/views/CreateGroup.vue'))
const NotifySettings = loadView(() => import('@/plugins/element/notify-settings'), () => import('@/views/NotifySettings.vue'))

Vue.use(VueRouter)

const routes = [
  { path: '/login', component: Login },
  { path: '/register', component: Register },
  { path: '/', component: Layout,
    children: [
      { path: '', component: Home },
      { path: 'user', component: User, meta: { roles: ['admin'] } },
      { path: 'notice', component: Notice, meta: { roles: ['admin'] } },
      { path: 'imSingle', component: ImSingle },
      { path: 'imGroup', component: ImGroup },
      { path: 'createGroup', component: CreateGroup, meta: { roles: ['admin', 'teacher'] } },
      { path: 'person', component: Person },
      { path: 'password', component: Password },
      { path: 'notifySettings', component: NotifySettings },
    ]
  },
]

const router = new VueRouter({
  mode: 'history',
  base: process.env.BASE_URL,
  routes
})

const originalPush = VueRouter.prototype.push
VueRouter.prototype.push = function push(location) {
  return originalPush.call(this, location).catch(err => err)
}

// 路由守卫
router.beforeEach(async (to, from, next) => {
  const publicRoute = to.path === '/login' || to.path === '/register'
  let user = readUser()
  if (!user && !publicRoute) {
    try {
      const httpResponse = await fetch(`${API_BASE_URL}/user/me`, { credentials: 'include' })
      if (!httpResponse.ok) return next('/login')
      const response = await httpResponse.json()
      if (response && response.code === '0') user = writeUser(response.data)
    } catch (e) {
      return next('/login')
    }
  }
  if (!user && !publicRoute) return next('/login')
  const roles = to.matched.flatMap(record => record.meta.roles || [])
  if (roles.length && (!user || !roles.includes((user.role || '').toLowerCase()))) {
    return next('/')
  }
  next();
})

export default router
