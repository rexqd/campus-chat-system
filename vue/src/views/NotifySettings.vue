<template>
  <div style="padding: 20px;">
    <div style="margin-bottom: 20px;">
      <h2><i class="el-icon-message"></i> 消息提醒设置</h2>
      <p style="color: #999; font-size: 14px;">自定义您的消息通知方式</p>
    </div>

    <el-card shadow="hover">
      <el-form :model="settings" label-width="120px" style="max-width: 600px;">
        
        <!-- 声音提醒 -->
        <el-form-item label="声音提醒">
          <el-switch
            v-model="settings.soundNotify"
            :active-value="1"
            :inactive-value="0"
            active-text="开启"
            inactive-text="关闭"
            active-color="#67C23A"
            @change="playTestSound">
          </el-switch>
          <div style="font-size: 12px; color: #999; margin-top: 5px;">
            收到新消息时播放提示音
          </div>
        </el-form-item>

        <!-- 震动提醒 -->
        <el-form-item label="震动提醒">
          <el-switch
            v-model="settings.vibrateNotify"
            :active-value="1"
            :inactive-value="0"
            active-text="开启"
            inactive-text="关闭"
            active-color="#67C23A"
            @change="testVibrate">
          </el-switch>
          <div style="font-size: 12px; color: #999; margin-top: 5px;">
            收到新消息时震动提醒（需设备支持）
          </div>
        </el-form-item>

        <!-- 免打扰模式 -->
        <el-form-item label="免打扰模式">
          <el-switch
            v-model="settings.dndMode"
            :active-value="1"
            :inactive-value="0"
            active-text="开启"
            inactive-text="关闭"
            active-color="#E6A23C">
          </el-switch>
          <div style="font-size: 12px; color: #999; margin-top: 5px;">
            开启后在设定时间段内不接收消息提醒
          </div>
        </el-form-item>

        <!-- 免打扰时间段 -->
        <el-form-item label="免打扰时间段" v-if="settings.dndMode === 1">
          <div style="display: flex; align-items: center; gap: 10px;">
            <el-time-select
              v-model="settings.dndStartTime"
              :picker-options="{
                start: '00:00',
                step: '00:30',
                end: '23:30'
              }"
              placeholder="开始时间">
            </el-time-select>
            <span>至</span>
            <el-time-select
              v-model="settings.dndEndTime"
              :picker-options="{
                start: '00:00',
                step: '00:30',
                end: '23:30'
              }"
              placeholder="结束时间">
            </el-time-select>
          </div>
          <div style="font-size: 12px; color: #999; margin-top: 5px;">
            例如：22:00 至 08:00（晚上10点到早上8点免打扰）
          </div>
        </el-form-item>

        <!-- 当前状态提示 -->
        <el-alert
          v-if="isInDndPeriod"
          title="当前处于免打扰时段"
          type="warning"
          :closable="false"
          show-icon
          style="margin-bottom: 20px;">
          <template slot>
            您不会收到消息提醒，直到 {{ settings.dndEndTime }}
          </template>
        </el-alert>

        <!-- 保存按钮 -->
        <el-form-item>
          <el-button type="primary" @click="saveSettings" :loading="saving">
            <i class="el-icon-check"></i> 保存设置
          </el-button>
          <el-button @click="resetSettings">
            <i class="el-icon-refresh"></i> 恢复默认
          </el-button>
          <el-button type="success" @click="testNotification" plain>
            <i class="el-icon-bell"></i> 测试通知
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 提示卡片 -->
    <el-card shadow="hover" style="margin-top: 20px;">
      <div slot="header">
        <i class="el-icon-info"></i> 使用说明
      </div>
      <ul style="line-height: 2; color: #606266;">
        <li><strong>声音提醒：</strong>收到新消息时播放提示音</li>
        <li><strong>震动提醒：</strong>在支持震动的设备上震动提醒（如手机、平板）</li>
        <li><strong>免打扰模式：</strong>在指定时间段内静音所有消息通知</li>
        <li><strong>提示：</strong>即使关闭提醒，您仍然可以在聊天界面看到新消息</li>
      </ul>
    </el-card>

    <!-- 音频元素（用于播放提示音） -->
    <audio ref="notifySound" src="/notify.mp3" preload="auto"></audio>
  </div>
</template>

<script>
import request from "@/utils/request";
import { readUser, writeUser } from "@/utils/session";

export default {
  name: "NotifySettings",
  data() {
    return {
      settings: {
        soundNotify: 1,
        vibrateNotify: 1,
        dndMode: 0,
        dndStartTime: null,
        dndEndTime: null
      },
      saving: false
    }
  },
  computed: {
    // 判断当前是否在免打扰时段
    isInDndPeriod() {
      if (this.settings.dndMode !== 1 || !this.settings.dndStartTime || !this.settings.dndEndTime) {
        return false
      }
      
      const now = new Date()
      const currentTime = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
      
      const start = this.settings.dndStartTime
      const end = this.settings.dndEndTime
      
      // 处理跨天的情况（如22:00-08:00）
      if (start > end) {
        return currentTime >= start || currentTime <= end
      } else {
        return currentTime >= start && currentTime <= end
      }
    }
  },
  mounted() {
    this.loadSettings()
  },
  methods: {
    // 加载设置
    loadSettings() {
      request.get('/user/notifySettings').then(res => {
        if (res.code === '0') {
          this.settings = res.data
          // 保存到localStorage
          localStorage.setItem('notifySettings', JSON.stringify(this.settings))
        }
      }).catch(err => {
        console.error('加载设置失败:', err)
      })
    },
    
    // 保存设置
    saveSettings() {
      this.saving = true
      request.post('/user/notifySettings', this.settings).then(res => {
        if (res.code === '0') {
          this.$message.success('设置保存成功')
          // 保存到localStorage
          localStorage.setItem('notifySettings', JSON.stringify(this.settings))
          
          // 更新用户信息
          const user = readUser() || {}
          user.soundNotify = this.settings.soundNotify
          user.vibrateNotify = this.settings.vibrateNotify
          user.dndMode = this.settings.dndMode
          user.dndStartTime = this.settings.dndStartTime
          user.dndEndTime = this.settings.dndEndTime
          writeUser(user)
        } else {
          this.$message.error(res.msg)
        }
      }).finally(() => {
        this.saving = false
      })
    },
    
    // 恢复默认设置
    resetSettings() {
      this.$confirm('确定要恢复默认设置吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.settings = {
          soundNotify: 1,
          vibrateNotify: 1,
          dndMode: 0,
          dndStartTime: null,
          dndEndTime: null
        }
        this.saveSettings()
      }).catch(() => {})
    },
    
    // 测试通知
    testNotification() {
      if (this.isInDndPeriod) {
        this.$message.warning('当前处于免打扰时段')
        return
      }
      
      // 播放声音
      if (this.settings.soundNotify === 1) {
        this.playTestSound()
      }
      
      // 震动
      if (this.settings.vibrateNotify === 1) {
        this.testVibrate()
      }
      
      // 显示浏览器通知
      if ('Notification' in window && Notification.permission === 'granted') {
        new Notification('测试通知', {
          body: '这是一条测试消息',
          icon: '/favicon.svg'
        })
      } else if ('Notification' in window && Notification.permission !== 'denied') {
        Notification.requestPermission().then(permission => {
          if (permission === 'granted') {
            new Notification('测试通知', {
              body: '这是一条测试消息',
              icon: '/favicon.svg'
            })
          }
        })
      }
      
      this.$message.success('测试通知已发送')
    },
    
    // 播放测试音
    playTestSound() {
      if (this.settings.soundNotify === 1) {
        try {
          const audio = this.$refs.notifySound
          audio.currentTime = 0
          audio.play().catch(err => {
            console.error('播放声音失败:', err)
          })
        } catch (err) {
          console.error('播放声音失败:', err)
        }
      }
    },
    
    // 测试震动
    testVibrate() {
      if (this.settings.vibrateNotify === 1) {
        if ('vibrate' in navigator) {
          navigator.vibrate([200, 100, 200])  // 震动200ms，停100ms，再震200ms
          this.$message.success('震动测试（需设备支持）')
        } else {
          this.$message.info('当前设备不支持震动功能')
        }
      }
    }
  }
}
</script>

<style scoped>
.el-form-item {
  margin-bottom: 25px;
}

.el-card {
  border-radius: 8px;
}
</style>
