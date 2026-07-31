<template>
  <div class="layout-wrapper" :class="{'dark-mode': isDarkMode}">
    <!-- 头部区域 -->
    <div class="header">
      <div class="header-left">
        <!-- 优化logo展示 -->
        <img src="@/assets/avatars/chat.svg" alt="在线聊天室 Logo" class="header-logo">
        <div class="title">在线聊天室</div>
      </div>
      <div class="header-center"></div>
      <div class="header-right">
        <!-- 深色模式切换 -->
        <div class="theme-toggle" @click="toggleDarkMode" :title="isDarkMode ? '切换为浅色模式' : '切换为深色模式'">
          <i :class="isDarkMode ? 'el-icon-sunny' : 'el-icon-moon'"></i>
        </div>
        <el-dropdown>
          <div class="header-dropdown">
            <!-- 增加默认头像兜底（解决头像加载失败问题） -->
            <img
              :src="user.avatar || '@/assets/default-avatar.png'"
              alt="用户头像"
              class="user-avatar"
            >
            <div class="user-info">
              <span class="user-name">{{ user.name || '未登录' }}</span>
              <i class="el-icon-arrow-down user-arrow"></i>
            </div>
          </div>
          <el-dropdown-menu slot="dropdown" class="user-dropdown-menu">
            <el-dropdown-item>
              <div @click="$router.push('/person')" class="dropdown-item">个人中心</div>
            </el-dropdown-item>
            <el-dropdown-item>
              <div @click="$router.push('/password')" class="dropdown-item">修改密码</div>
            </el-dropdown-item>
            <el-dropdown-item>
              <div @click="logout" class="dropdown-item logout-item">退出</div>
            </el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </div>
    </div>

    <!-- 主体布局 -->
    <el-container class="main-container">
      <!-- 侧边栏 -->
      <el-aside class="sidebar-container">
        <el-menu
          :default-active="$route.path"
          :default-openeds="['1','2','3']"
          router
          :background-color="isDarkMode ? '#1a1a2e' : '#2C3E50'"
          :text-color="isDarkMode ? '#b8b8d1' : '#ECF0F1'"
          :active-text-color="isDarkMode ? '#00d4ff' : '#ffffff'"
          class="sidebar-menu"
        >
          <el-submenu index="1" class="sidebar-submenu">
            <template slot="title">
              <i class="el-icon-s-home sidebar-icon"></i>
              <span>系统首页</span>
            </template>
            <el-menu-item index="/" class="sidebar-menu-item">
              <i class="el-icon-position sidebar-icon"></i>
              <span slot="title">系统首页</span>
            </el-menu-item>
          </el-submenu>
          <el-submenu index="2" class="sidebar-submenu">
            <template slot="title">
              <i class="el-icon-s-custom sidebar-icon"></i>
              <span>聊天室</span>
            </template>
            <el-menu-item-group>
              <el-menu-item index="/imSingle" class="sidebar-menu-item">
                <i class="el-icon-chat-round sidebar-icon"></i>
                <span slot="title">单人聊天</span>
              </el-menu-item>
              <el-menu-item index="/imGroup" class="sidebar-menu-item">
                <i class="el-icon-chat-dot-round sidebar-icon"></i>
                <span slot="title">群组聊天</span>
              </el-menu-item>
              <el-menu-item index="/notifySettings" class="sidebar-menu-item">
                <i class="el-icon-message sidebar-icon"></i>
                <span slot="title">消息提醒</span>
              </el-menu-item>
            </el-menu-item-group>
          </el-submenu>
          <el-submenu index="3" v-if="user.role === 'ADMIN'" class="sidebar-submenu">
            <template slot="title">
              <i class="el-icon-s-tools sidebar-icon"></i>
              <span>系统管理</span>
            </template>
            <el-menu-item-group>
              <el-menu-item index="/user" class="sidebar-menu-item">
                <i class="el-icon-user sidebar-icon"></i>
                <span slot="title">用户管理</span>
              </el-menu-item>
              <el-menu-item index="/notice" class="sidebar-menu-item">
                <i class="el-icon-bell sidebar-icon"></i>
                <span slot="title">系统公告</span>
              </el-menu-item>
              <el-menu-item index="4" class="sidebar-menu-item" @click="logout">
                <i class="el-icon-switch-button sidebar-icon"></i>
                <span slot="title">退出登录</span>
              </el-menu-item>
            </el-menu-item-group>
          </el-submenu>
        </el-menu>
      </el-aside>

      <!-- 主内容区 -->
      <el-main class="content-container">
        <router-view/>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import request from '@/utils/request'
import { clearUser, readUser, writeUser } from '@/utils/session'

export default {
  name: "Layout",
  data () {
    return {
      user: readUser() || {},
      isDarkMode: localStorage.getItem("darkMode") === "true" || false
    }
  },
  mounted() {
    this.$bus.$on('updateAvatar', (avatar) => {
      this.user.avatar = avatar
      writeUser(this.user)
    })
  },
  methods: {
    logout() {
      request.post('/user/logout').finally(() => {
        clearUser();
        this.$router.push("/login");
      })
    },
    toggleDarkMode() {
      this.isDarkMode = !this.isDarkMode
      localStorage.setItem("darkMode", this.isDarkMode)
    }
  }
}
</script>

<style scoped>
/* 全局布局容器 */
.layout-wrapper {
  width: 100%;
  height: 100vh;
  overflow: hidden;
  background-color: #f8fafc;
}

/* 头部样式优化 */
.header {
  display: flex;
  height: 68px;
  line-height: 68px;
  background: #2C3E50;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  position: relative;
  z-index: 10;
}

.header-left {
  width: 300px;
  display: flex;
  align-items: center;
  padding-left: 30px;
}

.header-logo {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 2px solid rgba(255, 255, 255, 0.8);
}

.header-left .title {
  flex: 1;
  color: #ffffff;
  cursor: pointer;
  margin-left: 12px;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.header-center {
  flex: 1;
}

.header-right {
  width: 220px;
  padding-right: 24px;
  text-align: right;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
}

/* 深色模式切换按钮 */
.theme-toggle {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s;
  background-color: rgba(255, 255, 255, 0.1);
}

.theme-toggle:hover {
  background-color: rgba(255, 255, 255, 0.2);
  transform: rotate(180deg);
}

.theme-toggle i {
  font-size: 20px;
  color: #ffffff;
}

.header-dropdown {
  display: flex;
  align-items: center;
  justify-content: right;
  cursor: pointer;
  padding: 0 8px;
  border-radius: 8px;
  transition: background-color 0.2s;
}

.header-dropdown:hover {
  background-color: rgba(255, 255, 255, 0.1);
}

.user-avatar {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  border: 2px solid rgba(255, 255, 255, 0.9);
}

.user-info {
  margin-left: 10px;
  display: flex;
  align-items: center;
}

.user-name {
  color: #ffffff;
  font-size: 14px;
  font-weight: 500;
}

.user-arrow {
  color: #ffffff;
  font-size: 12px;
  margin-left: 6px;
  transition: transform 0.2s;
}

.header-dropdown:hover .user-arrow {
  transform: rotate(180deg);
}

/* 下拉菜单样式 */
::v-deep .user-dropdown-menu {
  width: 120px !important;
  text-align: center !important;
  border-radius: 8px !important;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15) !important;
  border: none !important;
  padding: 8px 0 !important;
}

.dropdown-item {
  padding: 4px 0;
  border-radius: 4px;
  transition: background-color 0.2s;
  cursor: pointer;
  font-size: 14px;
}

.dropdown-item:hover {
  background-color: #f0f9ff;
  color: #00A896;
}

.logout-item:hover {
  color: #f56c6c;
}

/* 主体布局 */
.main-container {
  height: calc(100vh - 68px);
}

/* 侧边栏样式 */
.sidebar-container {
  overflow: hidden;
  min-height: 100%;
  background-color: #2C3E50;
  width: 250px !important;
  border-radius: 0 16px 16px 0;
  box-shadow: 2px 0 12px rgba(0, 0, 0, 0.08);
  margin-top: 4px;
  transition: background-color 0.3s;
}

::v-deep .sidebar-menu {
  border-right: none !important;
  background-color: transparent !important;
  padding: 16px 0;
  height: 100%;
}

/* 侧边栏子菜单 */
::v-deep .sidebar-submenu {
  margin: 4px 0;
}

::v-deep .sidebar-submenu > .el-submenu__title {
  padding: 0 24px !important;
  height: 48px !important;
  line-height: 48px !important;
  border-radius: 8px 0 0 8px;
  margin: 0 8px;
  transition: background-color 0.2s;
}

::v-deep .sidebar-submenu > .el-submenu__title:hover {
  background-color: rgba(255, 255, 255, 0.1);
}

/* 侧边栏菜单项 */
::v-deep .sidebar-menu-item {
  padding: 0 24px !important;
  height: 44px !important;
  line-height: 44px !important;
  border-radius: 8px 0 0 8px;
  margin: 2px 8px;
  transition: background-color 0.2s;
}

::v-deep .sidebar-menu-item:hover {
  background-color: rgba(255, 255, 255, 0.1);
}

/* 侧边栏激活项 */
::v-deep .el-menu-item.is-active {
  background-color: rgba(255, 255, 255, 0.2) !important;
  color: #ffffff !important;
  font-weight: 500;
}

/* 侧边栏图标 */
.sidebar-icon {
  margin-right: 10px !important;
  font-size: 16px;
}

/* 主内容区 */
.content-container {
  padding: 24px !important;
  background-color: #f8fafc;
  border-radius: 16px 0 0 0;
}

/* 全局滚动条优化（可选） */
::v-deep ::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::v-deep ::-webkit-scrollbar-thumb {
  background-color: rgba(44, 62, 80, 0.3);
  border-radius: 3px;
}

::v-deep ::-webkit-scrollbar-track {
  background-color: #f8fafc;
}

/* ==================== 深色模式样式 ==================== */
.dark-mode {
  background-color: #0f0f23;
}

.dark-mode .header {
  background: linear-gradient(120deg, #1a1a2e 0%, #16213e 100%);
}

.dark-mode .sidebar-container {
  background-color: #1a1a2e;
  box-shadow: 2px 0 12px rgba(0, 0, 0, 0.3);
}

.dark-mode .content-container {
  background-color: #0f0f23;
}

.dark-mode ::v-deep .sidebar-submenu > .el-submenu__title:hover {
  background-color: rgba(255, 255, 255, 0.05);
}

.dark-mode ::v-deep .sidebar-menu-item:hover {
  background-color: rgba(255, 255, 255, 0.05);
}

.dark-mode ::v-deep .el-menu-item.is-active {
  background-color: rgba(0, 212, 255, 0.15) !important;
  color: #00d4ff !important;
}

.dark-mode ::v-deep ::-webkit-scrollbar-track {
  background-color: #1a1a2e;
}

.dark-mode ::v-deep ::-webkit-scrollbar-thumb {
  background-color: rgba(255, 255, 255, 0.1);
}
</style>
