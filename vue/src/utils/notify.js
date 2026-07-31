// 消息通知工具类
class NotifyUtil {
  constructor() {
    this.settings = this.loadSettings()
    this.audio = null
    this.initAudio()
  }

  // 加载通知设置
  loadSettings() {
    const settingsStr = localStorage.getItem('notifySettings')
    if (settingsStr) {
      return JSON.parse(settingsStr)
    }
    // 默认设置
    return {
      soundNotify: 1,
      vibrateNotify: 1,
      dndMode: 0,
      dndStartTime: null,
      dndEndTime: null
    }
  }

  // 初始化音频
  initAudio() {
    this.audio = new Audio('/notify.mp3')
    this.audio.preload = 'auto'
  }

  // 刷新设置
  refreshSettings() {
    this.settings = this.loadSettings()
  }

  // 判断是否在免打扰时段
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

  // 发送通知
  notify(title, body, options = {}) {
    // 刷新设置
    this.refreshSettings()

    // 如果在免打扰时段，不发送通知
    if (this.isInDndPeriod()) {
      console.log('当前处于免打扰时段，不发送通知')
      return
    }

    // 播放声音
    if (this.settings.soundNotify === 1) {
      this.playSound()
    }

    // 震动
    if (this.settings.vibrateNotify === 1) {
      this.vibrate()
    }

    // 显示浏览器通知
    this.showBrowserNotification(title, body, options)
  }

  // 播放提示音
  playSound() {
    try {
      if (this.audio) {
        this.audio.currentTime = 0
        this.audio.play().catch(err => {
          console.error('播放声音失败:', err)
        })
      }
    } catch (err) {
      console.error('播放声音失败:', err)
    }
  }

  // 震动
  vibrate() {
    if ('vibrate' in navigator) {
      navigator.vibrate([200, 100, 200])  // 震动200ms，停100ms，再震200ms
    }
  }

  // 显示浏览器通知
  showBrowserNotification(title, body, options = {}) {
    if (!('Notification' in window)) {
      console.log('浏览器不支持通知')
      return
    }

    if (Notification.permission === 'granted') {
      new Notification(title, {
        body: body,
        icon: options.icon || '/favicon.svg',
        badge: options.badge || '/favicon.svg',
        tag: options.tag || 'chat-notification',
        requireInteraction: options.requireInteraction || false
      })
    } else if (Notification.permission !== 'denied') {
      Notification.requestPermission().then(permission => {
        if (permission === 'granted') {
          new Notification(title, {
            body: body,
            icon: options.icon || '/favicon.svg',
            badge: options.badge || '/favicon.svg',
            tag: options.tag || 'chat-notification'
          })
        }
      })
    }
  }

  // 请求通知权限
  requestPermission() {
    if ('Notification' in window && Notification.permission === 'default') {
      Notification.requestPermission()
    }
  }
}

// 创建单例
const notifyUtil = new NotifyUtil()

export default notifyUtil
