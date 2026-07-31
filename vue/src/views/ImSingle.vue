<template>
  <div>
    <div class="main-body-content">
      <div style="display: flex; align-items: flex-start">
        <div style="width: 200px; border: 1px solid #ddd; border-radius: 5px; height: calc(50vh + 125px);">
					<div style="padding: 10px; border-bottom: 1px solid #ddd; color: #000; background-color: #eee">管理员</div>
					<div class="user-list-box">
						<div class="user-list-item" v-for="item in users.admin" @click="selectToUser(item)">
							<img :src="item.avatar" style="width: 30px; height: 30px; border-radius: 50%">
							<span style="flex: 1; margin-left: 10px;" :style="{ color: item.role+ '_' + item.name === toUser ? '#3a8ee6' : '' }">{{ item.name }}</span>
							<div class="user-list-item-badge" v-if="unRead?.[item.role + '_' + item.name]">{{ unRead?.[item.role + '_' + item.name] }}</div>
						</div>
					</div>
					<div style="padding: 10px; border-bottom: 1px solid #ddd; color: #000; background-color: #eee">教师</div>
					<div class="user-list-box" style="height: 30%">
            <div class="user-list-item" v-for="item in users.teacher" @click="selectToUser(item)">
              <img :src="item.avatar" style="width: 30px; height: 30px; border-radius: 50%">
              <span style="flex: 1; margin-left: 10px;" :style="{ color: item.role+ '_' + item.name === toUser ? '#3a8ee6' : '' }">{{ item.name }}</span>
              <div class="user-list-item-badge" v-if="unRead?.[item.role + '_' + item.name]">{{ unRead?.[item.role + '_' + item.name] }}</div>
            </div>
					</div>
					<div style="padding: 10px; border-bottom: 1px solid #ddd; color: #000; background-color: #eee">学生</div>
					<div class="user-list-box" style="height: 30%; overflow-y: scroll">
						<div class="user-list-item" v-for="item in users.student" @click="selectToUser(item)">
							<img :src="item.avatar" style="width: 30px; height: 30px; border-radius: 50%">
							<span style="flex: 1; margin-left: 10px;" :style="{ color: item.role+ '_' + item.name === toUser ? '#3a8ee6' : '' }">{{ item.name }}</span>
							<div class="user-list-item-badge" v-if="unRead?.[item.role + '_' + item.name]">{{ unRead?.[item.role + '_' + item.name] }}</div>
						</div>
					</div>
					<!-- AI助手 -->
					<div style="padding: 10px; border-bottom: 1px solid #ddd; color: #000; background-color: #eee">AI助手</div>
					<div class="user-list-box">
						<div class="user-list-item" @click="selectAiHelper">
							<div style="width: 30px; height: 30px; border-radius: 50%; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); display: flex; align-items: center; justify-content: center; color: white; font-weight: bold; font-size: 14px;">🤖</div>
							<span style="flex: 1; margin-left: 10px;" :style="{ color: toUser === 'AI_AI助手' ? '#3a8ee6' : '' }">AI助手</span>
							<div class="user-list-item-badge" v-if="unRead?.['AI_AI助手']">{{ unRead['AI_AI助手'] }}</div>
						</div>
					</div>
        </div>
        <!--  中间部分  -->
        <div style="width: 50%; border: 1px solid #ddd; border-radius: 5px; background-color: #f1f1f1; margin: 0 10px;">
          <div style="padding: 0 15px; border-bottom: 1px solid #ddd; color: #000; background-color: #eee; height: 60px; display: flex; align-items: center; justify-content: space-between;">
            <span>{{ toUser?.substring(toUser.indexOf('_') + 1) }}</span>
            <el-button
              v-if="toUser"
              size="mini"
              type="primary"
              icon="el-icon-download"
              @click="exportSingleChat">
              导出记录
            </el-button>
          </div>
          <!-- 消息搜索框 -->
          <div style="padding: 10px; background-color: #fff; border-bottom: 1px solid #ddd;">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索聊天记录..."
              prefix-icon="el-icon-search"
              size="small"
              clearable
              @input="handleSearch"
              @clear="clearSearch">
              <el-button slot="append" icon="el-icon-close" @click="clearSearch" v-if="searchKeyword"></el-button>
            </el-input>
            <!-- 搜索结果提示 -->
            <div v-if="searchResults.length > 0" style="margin-top: 5px; font-size: 12px; color: #909399;">
              找到 {{ searchResults.length }} 条结果
              <span v-if="currentSearchIndex >= 0" style="margin-left: 10px;">
                {{ currentSearchIndex + 1 }} / {{ searchResults.length }}
              </span>
              <el-button-group style="margin-left: 10px;">
                <el-button size="mini" icon="el-icon-arrow-up" @click="prevSearchResult" :disabled="currentSearchIndex <= 0"></el-button>
                <el-button size="mini" icon="el-icon-arrow-down" @click="nextSearchResult" :disabled="currentSearchIndex >= searchResults.length - 1"></el-button>
              </el-button-group>
            </div>
          </div>
          <div class="im-message-box">
            <div v-for="item in messages" :key="item.id">
              <!--  右边的气泡 -->
              <div class="message-item-wrapper" :class="{'message-send-animation': item.isNew}"
                   style="display: flex; flex-direction: row-reverse; align-items: flex-start; margin-bottom: 15px;"
                   v-if="item.fromuser === fromUser">
                <img :src="item.fromavatar" alt=""
                     style="width: 40px; height: 40px; border-radius: 50%; margin-left: 10px">
                <!-- 撤回消息显示 -->
                <div v-if="item.recalled === 1" class="im-message im-message-recalled">您撤回了一条消息</div>
                <!-- 正常消息 -->
                <div v-else class="message-wrapper message-wrapper-right" @mouseenter="showRecallBtn(item)" @mouseleave="hideRecallBtn(item)">
                  <!-- 转发标识 -->
                  <div v-if="item.forwarded === 1" class="forward-label">
                    <i class="el-icon-share"></i> 转发自 {{ item.forwardFrom?.substring(item.forwardFrom.indexOf('_') + 1) }}
                  </div>
                  <!-- 引用消息显示 -->
                  <div v-if="item.replyId" class="reply-message-box">
                    <div class="reply-user">{{ item.replyUser }}</div>
                    <div class="reply-content" v-text="plainText(item.replyContent)"></div>
                  </div>
                  <div class="im-message im-message-right" 
                       v-text="highlightKeyword(item.content)"
                       v-if="item.type === 'text'"
                       :class="{'search-highlight': isSearchResult(item.id)}"></div>
                  <div class="im-message" style="padding: 0" v-if="item.type === 'img'">
                    <!-- 注意  el-image 的load函数必须加上，否则无法触发滚动条到最底端 -->
                    <el-image style="width: 100px" :src="item.content" alt=""
                              :preview-src-list=[item.content] @load="scrollToBottom"></el-image>
                  </div>
                  <div class="im-message im-message-download" v-if="item.type === 'file'"
                       @click="download(item.content)">
                    <div><i class="el-icon-folder-opened"></i>
                      <span>{{ item.content.substring(item.content.indexOf('-') + 1) }}</span>
                    </div>
                  </div>
                  <!-- 撤回和引用按钮 -->
                  <div v-if="item.showRecall" class="message-actions">
                    <div v-if="canRecall(item)" class="action-btn recall-btn" @click.stop="recallMessage(item)">
                      <i class="el-icon-refresh-left"></i> 撤回
                    </div>
                    <div class="action-btn reply-btn" @click.stop="replyMessage(item)">
                      <i class="el-icon-chat-dot-round"></i> 引用
                    </div>
                    <div class="action-btn forward-btn" @click.stop="forwardMessage(item)" v-if="item.recalled !== 1">
                      <i class="el-icon-share"></i> 转发
                    </div>
                  </div>
                </div>
              </div>

              <!--  左边的气泡 -->
              <div class="message-item-wrapper" :class="{'message-receive-animation': item.isNew}"
                   style="display: flex; align-items: flex-start" v-else>
                <!-- AI头像特殊处理 -->
                <div v-if="item.fromavatar === 'ai-avatar'" style="width: 40px; height: 40px; border-radius: 50%; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); display: flex; align-items: center; justify-content: center; color: white; font-weight: bold; font-size: 20px; margin-right: 10px;">🤖</div>
                <img v-else :src="item.fromavatar" alt=""
                     style="width: 40px; height: 40px; border-radius: 50%; margin-right: 10px">
                <div style="width: 100%">
                  <div style="color: #888; font-size: 12px; width: 50%">
                    {{ item.fromuser?.substring(item.fromuser.indexOf('_') + 1) }}
                  </div>
                  <!-- 撤回消息显示 -->
                  <div v-if="item.recalled === 1" class="im-message im-message-recalled">
                    {{ item.fromuser?.substring(item.fromuser.indexOf('_') + 1) }}撤回了一条消息
                  </div>
                  <!-- 正常消息 -->
                  <div v-else class="message-wrapper" @mouseenter="showRecallBtn(item)" @mouseleave="hideRecallBtn(item)">
                    <!-- 转发标识 -->
                    <div v-if="item.forwarded === 1" class="forward-label">
                      <i class="el-icon-share"></i> 转发自 {{ item.forwardFrom?.substring(item.forwardFrom.indexOf('_') + 1) }}
                    </div>
                    <!-- 引用消息显示 -->
                    <div v-if="item.replyId" class="reply-message-box">
                      <div class="reply-user">{{ item.replyUser }}</div>
                      <div class="reply-content" v-text="plainText(item.replyContent)"></div>
                    </div>
                    <div class="im-message im-message-left" 
                         v-text="highlightKeyword(item.content)"
                         v-if="item.type === 'text'"
                         :class="{'search-highlight': isSearchResult(item.id)}"></div>
                    <div class="im-message" style="padding: 0" v-if="item.type === 'img'">
                      <!-- 注意  el-image 的load函数必须加上，否则无法触发滚动条到最底端 -->
                      <el-image style="width: 100px" :src="item.content" alt=""
                                :preview-src-list=[item.content]
                                @load="scrollToBottom"></el-image>
                    </div>
                    <div class="im-message im-message-download" v-if="item.type === 'file'"
                         @click="download(item.content)">
                      <div><i class="el-icon-folder-opened"></i>
                        <span>{{ item.content.substring(item.content.indexOf('-') + 1) }}</span>
                      </div>
                    </div>
                    <!-- 引用按钮 -->
                    <div v-if="item.showRecall" class="message-actions">
                      <div class="action-btn reply-btn" @click.stop="replyMessage(item)">
                        <i class="el-icon-chat-dot-round"></i> 引用
                      </div>
                      <div class="action-btn forward-btn" @click.stop="forwardMessage(item)" v-if="item.recalled !== 1">
                        <i class="el-icon-share"></i> 转发
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 引用提示框 -->
          <div v-if="replyingMessage" class="replying-box">
            <div style="flex: 1">
              <div style="color: #409EFF; font-size: 12px; margin-bottom: 3px">
                <i class="el-icon-chat-dot-round"></i> 引用 {{ replyingMessage.fromuser?.substring(replyingMessage.fromuser.indexOf('_') + 1) || replyingMessage.name }} 的消息
              </div>
              <div class="replying-content" v-text="plainText(replyingMessage.content)"></div>
            </div>
            <i class="el-icon-close" @click="cancelReply" style="cursor: pointer; font-size: 18px; color: #999"></i>
          </div>

          <!-- 输入区域 -->
          <div style="padding: 10px 5px; border-top: 1px solid #ddd; display: flex; align-items: center; width: 100%;">
            <el-popover placement="top" width="300" trigger="click">
              <div class="emoji-box">
                <span v-for="(item, index) in emojis" :key="index"
                      style="margin-right: 5px; font-size: 20px; cursor: pointer" v-text="item"
                      @click="clickEmoji(item)">
                </span>
              </div>
              <i slot="reference" class="el-icon-sunny" style="font-size: 22px; color: #666;"></i>
            </el-popover>
            <div style="margin-left: 5px">
              <el-upload :action="uploadUrl" :with-credentials="true" :show-file-list="false" :on-success="handleFile">
                <i class="el-icon-folder-opened" style="font-size: 20px; color: #666;"></i>
              </el-upload>
            </div>
            <div id="im-content" contenteditable
                 @paste="handlePaste"
                 @keydown="handleKeydown"
                 style="flex: 1; background-color: #fff; margin: 0 5px; padding: 10px; border: 1px solid #ddd; border-radius: 2px; outline: none; font-size: 14px;"></div>
            <el-button type="primary" @click="send" :loading="sending" style="border: none">
              {{ sending ? '发送中' : '发送' }}
            </el-button>
          </div>

        </div>
        <!--  中间部分结束  -->
      </div>
    </div>

    <!-- 转发对话框 -->
    <el-dialog title="转发消息" :visible.sync="forwardDialogVisible" width="500px">
      <div style="max-height: 400px; overflow-y: auto;">
        <div style="margin-bottom: 10px; color: #666; font-size: 13px;">
          <i class="el-icon-info"></i> 选择转发到：
        </div>
        
        <!-- 用户列表 -->
        <el-collapse accordion>
          <el-collapse-item title="管理员" name="1">
            <div class="forward-user-item" v-for="item in users.admin" :key="item.id" @click="selectForwardTarget('single', item)">
              <img :src="normalizeAvatarUrl(item.avatar, item.role, item.name)" @error="onImgError($event, 'user')" style="width: 35px; height: 35px; border-radius: 50%; margin-right: 10px;">
              <span>{{ item.name }}</span>
            </div>
          </el-collapse-item>
          <el-collapse-item title="教师" name="2">
            <div class="forward-user-item" v-for="item in users.teacher" :key="item.id" @click="selectForwardTarget('single', item)">
              <img :src="normalizeAvatarUrl(item.avatar, item.role, item.name)" @error="onImgError($event, 'teacher')" style="width: 35px; height: 35px; border-radius: 50%; margin-right: 10px;">
              <span>{{ item.name }}</span>
            </div>
          </el-collapse-item>
          <el-collapse-item title="学生" name="3">
            <div class="forward-user-item" v-for="item in users.student" :key="item.id" @click="selectForwardTarget('single', item)">
              <img :src="normalizeAvatarUrl(item.avatar, item.role, item.name)" @error="onImgError($event, 'user')" style="width: 35px; height: 35px; border-radius: 50%; margin-right: 10px;">
              <span>{{ item.name }}</span>
            </div>
          </el-collapse-item>
          <el-collapse-item title="群组" name="4">
            <div class="forward-user-item" v-for="item in chatGroups" :key="item.id" @click="selectForwardTarget('group', item)">
              <div style="width: 35px; height: 35px; border-radius: 50%; background: #409EFF; display: flex; align-items: center; justify-content: center; color: white; font-weight: bold; margin-right: 10px;">
                群
              </div>
              <span>{{ item.name }}</span>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="forwardDialogVisible = false">取 消</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import request from "@/utils/request";
import emojis from "@/assets/emoji";
import notifyUtil from "@/utils/notify";
import defaultUserAvatar from "@/assets/avatars/user.svg";
import defaultTeacherAvatar from "@/assets/avatars/teacher.svg";
import defaultAiAvatar from "@/assets/avatars/ai.svg";
import { API_BASE_URL } from "@/utils/config";
import { createAuthenticatedWebSocket, downloadBlob, normalizeStoredFileUrl, plainText as toPlainText } from "@/utils/chat";
import { readUser } from "@/utils/session";

let client
export default {
  data() {
    return {
      defaultUserAvatar,
      defaultTeacherAvatar,
      defaultAiAvatar,
      uploadUrl: API_BASE_URL + '/files/upload',
      user: {},
      permission: [],
      emojis: [],
      messages: [],
      users: {},
      fromUser: '',
      toUser: '',
      toAvatar: '',
      unRead: {},
      sending: false,
      searchKeyword: '',  // 搜索关键词
      searchResults: [],  // 搜索结果
      currentSearchIndex: -1,  // 当前搜索结果索引
      replyingMessage: null,  // 当前引用的消息
      forwardDialogVisible: false,  // 转发对话框显示
      forwardingMessage: null,  // 当前要转发的消息
      chatGroups: []  // 群组列表
    }
  },
  // 页面加载的时候，做一些事情，在created里面
  mounted() {
    this.emojis = emojis.split(',')
    this.user = readUser() || {}
    this.fromUser = (this.user.role || 'USER').toUpperCase() + '_' + this.user.name

    createAuthenticatedWebSocket(request, 'imserverSingle').then(socket => {
    if (this._isDestroyed) {
      socket.close()
      return
    }
    client = socket
    client.onopen = () => {
      console.log('websocket open')
    }
    client.onclose = () => {  // 页面刷新的时候和后台websocket服务关闭的时候
      console.log('websocket close')
    }
    client.onmessage = (msg) => {
      if (msg.data) {
        let json = JSON.parse(msg.data)
        // 处理撤回消息
        if (json.type === 'recall') {
          const message = this.messages.find(m => m.id === json.id)
          if (message) {
            message.recalled = 1
          }
          return
        }
        if (json.content && (json.fromuser === this.fromUser && json.touser === this.toUser)
            || json.touser === this.fromUser && json.fromuser === this.toUser) {  // 聊天消息
          // 标记为新消息，触发动画
          json.isNew = true
          this.messages.push(json)
          
          // 如果是收到别人的消息，发送通知
          if (json.touser === this.fromUser && json.fromuser !== this.fromUser) {
            // 获取发送者名称
            const fromName = json.fromuser ? json.fromuser.substring(json.fromuser.indexOf('_') + 1) : '用户'
            
            // 发送通知
            notifyUtil.notify(
              `单聊 - ${fromName}`,
              json.content.replace(/<[^>]*>/g, '').substring(0, 50),  // 去除HTML标签，只显示前50个字符
              {
                icon: json.fromavatar !== 'ai-avatar'
                  ? this.normalizeAvatarUrl(json.fromavatar, null, json.fromuser ? json.fromuser.substring(json.fromuser.indexOf('_') + 1) : '')
                  : this.defaultAiAvatar
              }
            )
          }
          
          // 500ms后移除动画标记
          setTimeout(() => {
            json.isNew = false
          }, 500)
          this.scrollToBottom()  // 滚动页面到最底部
        }
        // 加载消息数字
        if (this.toUser === json.fromuser) {
          this.setUnReadNums()   // 清空正在聊天人的消息数字
        } else {
          this.loadUnReadNums()
        }
      }
    }
    }).catch(error => this.$message.error(error.message || '无法建立聊天连接'))

    // 加载聊天数据
    this.load()

    // 查询用户
		request.get('/user').then(res => {
			res.data = res.data.filter(v => (v.role + '_' + v.name) !== this.fromUser && v.role === 'ADMIN')
			this.$set(this.users, 'admin', res.data)
		})
		request.get('/user').then(res => {
			res.data = res.data.filter(v => (v.role + '_' + v.name) !== this.fromUser && v.role === 'TEACHER')
			this.$set(this.users, 'teacher', res.data)
		})
		request.get('/user').then(res => {
			res.data = res.data.filter(v => (v.role + '_' + v.name) !== this.fromUser && v.role === 'STUDENT')
			this.$set(this.users, 'student', res.data)
		})

    // 查询群组列表
    request.get('/chatGroup/list').then(res => {
      if (res.code === '0') {
        this.chatGroups = res.data
      }
    })

  },
  beforeDestroy() {
    if (client) {
      client.close()
    }
  },
  // 定义一些页面上控件出发的事件调用的方法
  methods: {
    normalizeAvatarUrl(avatar, role, name) {
      const raw = (avatar || "").toString().trim();
      const lowerRole = (role || "").toString().toLowerCase();
      const lowerName = (name || "").toString().toLowerCase();
      const isAi = lowerRole === "ai" || lowerName === "ai助手" || lowerName === "ai";
      const isTeacherOrAdmin = lowerRole === "teacher" || lowerRole === "admin";

      if (!raw) {
        if (isAi) return this.defaultAiAvatar;
        if (isTeacherOrAdmin) return this.defaultTeacherAvatar;
        return this.defaultUserAvatar;
      }
      if (raw.includes("img.icons8.com")) {
        if (raw.includes("chatbot")) return this.defaultAiAvatar;
        if (raw.includes("teacher")) return this.defaultTeacherAvatar;
        return this.defaultUserAvatar;
      }
      return normalizeStoredFileUrl(raw);
    },
    onImgError(e, kind) {
      if (!e || !e.target) return;
      if (kind === "ai") e.target.src = this.defaultAiAvatar;
      else if (kind === "teacher") e.target.src = this.defaultTeacherAvatar;
      else e.target.src = this.defaultUserAvatar;
    },
    load() {
      request.get('/imsingle?fromUser=' + this.fromUser + '&toUser=' + this.toUser).then(res => {
        if (res.code === '0') {
          this.messages = res.data
          this.scrollToBottom()  // 滚动条滚动到最底部
        } else {
          this.$notify.error(res.msg)
        }
        this.loadUnReadNums()
      })
    },
    showRecallBtn(item) {
      this.$set(item, 'showRecall', true)
    },
    hideRecallBtn(item) {
      this.$set(item, 'showRecall', false)
    },
    canRecall(item) {
      // 判断是否可以2分钟内撤回
      if (!item.time) return false
      const messageTime = new Date(item.time).getTime()
      const now = new Date().getTime()
      const diff = (now - messageTime) / 1000 / 60 // 分钟
      return diff <= 2
    },
    recallMessage(item) {
      this.$confirm('确定要撤回这条消息吗?', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.post('/imsingle/recall/' + item.id).then(res => {
          if (res.code === '0') {
            this.$message.success('撤回成功')
            // 更新本地消息状态
            item.recalled = 1
            this.$set(item, 'showRecall', false)
            // 通过WebSocket通知对方
            if (client) {
              client.send(JSON.stringify({
                type: 'recall',
                id: item.id,
                fromuser: this.fromUser,
                touser: this.toUser
              }))
            }
          } else {
            this.$message.error(res.msg)
          }
        })
      }).catch(() => {})
    },
    setUnReadNums() {
      request.get('/imsingle?fromUser=' + this.fromUser + '&toUser=' + this.toUser).then(res => {
        this.loadUnReadNums()
      })
    },
    loadUnReadNums() {
      // 查询未读数量
      request.get('/imsingle/unReadNums?toUsername=' + this.fromUser).then(res => {
        this.unRead = res.data
      })
    },
    send() {
      if (!this.toUser) {
        this.$notify.error('请选择聊天用户')
        return
      }
      if (!client || client.readyState !== WebSocket.OPEN) {
        this.$message.error('聊天连接尚未就绪，请稍后重试')
        return
      }
      if (client) {
        let message = this.getMessage('text')
        if (!message) return
        
        // 显示发送中状态
        this.sending = true
        
        // 模拟发送延迟，让用户看到加载效果
        setTimeout(() => {
          client.send(JSON.stringify(message))
          this.sending = false
          // 清空引用
          this.replyingMessage = null
          
          // AI 对话由服务端处理，避免客户端伪造 AI 身份。
        }, 300)
      }
      document.getElementById('im-content').innerHTML = ''  // 清空输入框
    },
    // 调用AI聊天接口
    callAiChat(userMessage) {
      // 去除HTML标签，获取纯文本
      const text = userMessage.replace(/<[^>]*>/g, '')
      
      request.post('/ai/chat', {
        message: text,
        sessionKey: `single:${this.fromUser}`
      }).then(res => {
        if (res.code === '0' && res.data) {
          // 构造AI回复消息
          const aiMessage = {
            fromuser: 'AI_AI助手',
            fromavatar: 'ai-avatar',  // 标记为AI头像
            touser: this.fromUser,
            toavatar: this.user.avatar,
            content: res.data,
            type: 'text',
            time: new Date().toISOString()
          }
          
          // 发送到WebSocket（保存到数据库）
          if (client) {
            client.send(JSON.stringify(aiMessage))
          }
        } else {
          this.$message.error('AI回复失败: ' + (res.msg || '未知错误'))
        }
      }).catch(err => {
        console.error('AI调用失败:', err)
        this.$message.error('AI服务异常')
      })
    },
    // 处理键盘事件
    handleKeydown(e) {
      // Ctrl+Enter 发送消息
      if (e.ctrlKey && e.keyCode === 13) {
        e.preventDefault()
        this.send()
        return
      }
      // Enter发送消息，Shift+Enter换行
      if (e.keyCode === 13 && !e.shiftKey) {
        e.preventDefault()
        this.send()
      }
    },
    handleEnter(e) {
      // 按Enter发送消息，Shift+Enter换行
      if (!e.shiftKey) {
        e.preventDefault()
        this.send()
      }
    },
    selectToUser(item) {
      this.toUser = (item.role || 'USER').toUpperCase() + '_' + item.name
      this.toAvatar = item.avatar
      //查询聊天记录
      this.load()
    },
    // 选择AI助手
    selectAiHelper() {
      this.toUser = 'AI_AI助手'
      this.toAvatar = 'ai-avatar'  // 标记为AI头像
      // 查询聊天记录
      this.load()
    },
    download(file) {
      // 构建完整的下载URL
      request.get('/files/download', { params: { fileName: file }, responseType: 'blob' }).then(blob => {
        downloadBlob(blob, file.substring(file.indexOf('-') + 1))
      })
    },
    exportSingleChat() {
      if (!this.toUser) {
        this.$message.warning('请先选择聊天对象')
        return
      }
      request.get('/export/chat/single', {
        params: { toUser: this.toUser },
        responseType: 'blob'
      }).then(blob => {
        const targetName = this.toUser.substring(this.toUser.indexOf('_') + 1)
        downloadBlob(blob, `single-${this.user.name}-${targetName}.txt`)
        this.$message.success('聊天记录导出成功')
      }).catch(() => {
        this.$message.error('导出失败，请稍后重试')
      })
    },
    getMessage(type) {
      let inputBox = document.getElementById('im-content')
      const content = inputBox.innerText.trim()
      if (!content && type === 'text') {
        this.$notify.error('请输入聊天内容')
        return
      }
      const message = {
        fromuser: this.fromUser,
        fromavatar: this.user.avatar,
        touser: this.toUser,
        toavatar: this.toAvatar,
        content: content,
        type: type
      }
      // 如果有引用消息，添加引用信息
      if (this.replyingMessage) {
        message.replyId = this.replyingMessage.id
        message.replyContent = this.replyingMessage.content
        message.replyUser = this.replyingMessage.fromuser?.substring(this.replyingMessage.fromuser.indexOf('_') + 1) || this.replyingMessage.name
      }
      return message
    },
    handleFile(file) {
      if (client) {
        let message = this.getMessage('img')
        message.content = file.data
        let extName = file.data.substring(file.data.lastIndexOf('.') + 1)
        if (['png', 'jpg', 'jpeg', 'gif', 'bmp', 'tiff', 'svg', 'webp'].includes(extName)) {
          message.type = 'img'
        } else {
          message.type = 'file'
        }
        client.send(JSON.stringify(message))
      }
    },
    clickEmoji(emoji) {
      document.getElementById('im-content').textContent += emoji
    },
    scrollToBottom() {
      this.$nextTick(() => {
        // 设置聊天滚动条到底部
        let imMessageBox = document.getElementsByClassName("im-message-box")[0]
        //设置滚动条到最底部
        imMessageBox.scrollTop = imMessageBox.scrollHeight
        console.log('触发滚动')
      })
    },
    // 引用消息
    replyMessage(item) {
      this.replyingMessage = item
      // 聚焦到输入框
      this.$nextTick(() => {
        document.getElementById('im-content').focus()
      })
    },
    // 取消引用
    cancelReply() {
      this.replyingMessage = null
    },
    // 处理粘贴事件
    handlePaste(e) {
      const items = e.clipboardData && e.clipboardData.items;
      if (!items) return;
      
      for (let i = 0; i < items.length; i++) {
        const item = items[i];
        // 检查是否是图片
        if (item.type.indexOf('image') !== -1) {
          e.preventDefault(); // 阻止默认粘贴行为
          
          const file = item.getAsFile();
          if (file) {
            // 创建FormData上传
            const formData = new FormData();
            formData.append('file', file);
            
            this.$message.info('正在上传图片...');
            
            // 使用原生fetch上传（因为axios/request可能不支持FormData）
            fetch(API_BASE_URL + '/files/upload', {
              method: 'POST',
              body: formData,
              credentials: 'include'
            })
            .then(response => response.json())
            .then(res => {
              if (res.code === '0') {
                this.$message.success('图片上传成功');
                // 直接发送图片消息
                this.handleFile(res);
              } else {
                this.$message.error('图片上传失败: ' + (res.msg || '未知错误'));
              }
            })
            .catch(err => {
              console.error('上传错误:', err);
              this.$message.error('图片上传失败: ' + err.message);
            });
          }
          break;
        }
      }
    },
    // 搜索消息
    handleSearch() {
      if (!this.searchKeyword || this.searchKeyword.trim() === '' || !this.toUser) {
        this.clearSearch()
        return
      }
      
      request.get('/imsingle/search', {
        params: {
          fromUser: this.fromUser,
          toUser: this.toUser,
          keyword: this.searchKeyword.trim()
        }
      }).then(res => {
        if (res.code === '0') {
          this.searchResults = res.data
          if (this.searchResults.length > 0) {
            this.currentSearchIndex = 0
            this.scrollToSearchResult()
          } else {
            this.$message.info('未找到匹配的消息')
          }
        }
      })
    },
    // 清空搜索
    clearSearch() {
      this.searchKeyword = ''
      this.searchResults = []
      this.currentSearchIndex = -1
    },
    // 上一条搜索结果
    prevSearchResult() {
      if (this.currentSearchIndex > 0) {
        this.currentSearchIndex--
        this.scrollToSearchResult()
      }
    },
    // 下一条搜索结果
    nextSearchResult() {
      if (this.currentSearchIndex < this.searchResults.length - 1) {
        this.currentSearchIndex++
        this.scrollToSearchResult()
      }
    },
    // 滚动到搜索结果
    scrollToSearchResult() {
      if (this.currentSearchIndex < 0 || this.currentSearchIndex >= this.searchResults.length) return
      
      this.$nextTick(() => {
        const targetMessage = this.searchResults[this.currentSearchIndex]
        const messageBox = document.querySelector('.im-message-box')
        const messageElements = messageBox.querySelectorAll('.im-message')
        
        for (let i = 0; i < this.messages.length; i++) {
          if (this.messages[i].id === targetMessage.id) {
            const element = messageElements[i]
            if (element) {
              element.scrollIntoView({ behavior: 'smooth', block: 'center' })
              break
            }
          }
        }
      })
    },
    // 高亮关键词
    highlightKeyword(content) {
      return this.plainText(content)
    },
    plainText(content) {
      return toPlainText(content)
    },
    // 判断是否是搜索结果
    isSearchResult(messageId) {
      if (this.currentSearchIndex < 0 || this.currentSearchIndex >= this.searchResults.length) return false
      return this.searchResults[this.currentSearchIndex].id === messageId
    },
    // 转发消息
    forwardMessage(item) {
      this.forwardingMessage = item
      this.forwardDialogVisible = true
    },
    // 选择转发目标
    selectForwardTarget(type, target) {
      this.$confirm(`确定转发该消息到 ${target.name} 吗?`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }).then(() => {
        if (type === 'single') {
          this.forwardToSingleUser(target)
        } else if (type === 'group') {
          this.forwardToGroup(target)
        }
      }).catch(() => {})
    },
    // 转发给单个用户
    forwardToSingleUser(user) {
      if (!client) {
        this.$message.error('WebSocket连接异常')
        return
      }
      
      const forwardMsg = {
        fromuser: this.fromUser,
        fromavatar: this.user.avatar,
        touser: user.role + '_' + user.name,
        toavatar: user.avatar,
        content: this.forwardingMessage.content,
        type: this.forwardingMessage.type,
        forwarded: 1,
        forwardFrom: this.forwardingMessage.fromuser || this.forwardingMessage.name,
        forwardMsgId: this.forwardingMessage.id
      }
      
      client.send(JSON.stringify(forwardMsg))
      this.$message.success(`消息已转发给 ${user.name}`)
      this.forwardDialogVisible = false
      this.forwardingMessage = null
    },
    // 转发到群组
    forwardToGroup(group) {
      // 这里需要使用群聊WebSocket
      this.$message.info('转发到群组功能需要在群聊页面实现')
      // 可以实现跳转到群聊页面
      this.forwardDialogVisible = false
      this.forwardingMessage = null
    }
  }
}
</script>

<style scoped>
.im-message-box {
  height: 50vh;
  padding: 10px;
  overflow-y: auto;
  background: linear-gradient(135deg, #E3F2FD 0%, #F3E5F5 50%, #FFF9C4 100%);
  background-size: 400% 400%;
  animation: gradientShift 15s ease infinite;
}

@keyframes gradientShift {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

.emoji-box {
  height: 200px;
  overflow-y: scroll;
  line-height: 30px;
}

.user-list-box {
  overflow-y: auto;
}

.im-message-box::-webkit-scrollbar, .emoji-box::-webkit-scrollbar, .user-list-box::-webkit-scrollbar {
  width: 4px;
}

.im-message-box::-webkit-scrollbar-thumb, .emoji-box::-webkit-scrollbar-thumb, .user-list-box::-webkit-scrollbar-thumb {
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.1);
}

.im-message-box::-webkit-scrollbar-track, .emoji-box::-webkit-scrollbar-track, .user-list-box::-webkit-scrollbar-track {
  border-radius: 0;
  background: rgba(0, 0, 0, 0.1);
}

.im-message {
  font-size: 14px;
  padding: 10px;
  margin: 5px 0;
  border-radius: 5px;
  color: #000;
  max-width: 50%;
  line-height: 20px;
  width: fit-content;
}

.im-message-left {
  background-color: #fff;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.08);
}

.im-message-right {
  background-color: #26d470;
  box-shadow: 0 2px 4px rgba(38, 212, 112, 0.3);
}

.im-message-download {
  background-color: #DBEDFF;
  cursor: pointer;
}

.user-list-item {
  display: flex;
  padding: 10px;
  align-items: center;
  border-bottom: 1px solid #eee;
  cursor: pointer;
  font-size: 14px;
}

.user-list-item-badge {
  padding: 2px 6px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: white;
  background-color: red;
}

.user-list-item:nth-last-child(1) {
  border: none;
}

.message-wrapper {
  position: relative;
  display: inline-block;
  max-width: 70%;
}

.message-wrapper-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  width: 100%;
}

.message-actions {
  display: flex;
  gap: 8px;
  margin-top: 5px;
  justify-content: flex-end;
}

.action-btn {
  background-color: #f56c6c;
  color: white;
  padding: 6px 12px;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(245, 108, 108, 0.3);
}

.action-btn:hover {
  transform: scale(1.05);
  box-shadow: 0 2px 12px rgba(245, 108, 108, 0.5);
}

.recall-btn {
  background-color: #f56c6c;
}

.recall-btn:hover {
  background-color: #f45454;
}

.reply-btn {
  background-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

.reply-btn:hover {
  background-color: #66b1ff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.5);
}

.forward-btn {
  background-color: #67C23A;
  box-shadow: 0 2px 8px rgba(103, 194, 58, 0.3);
}

.forward-btn:hover {
  background-color: #85ce61;
  box-shadow: 0 2px 12px rgba(103, 194, 58, 0.5);
}

.im-message-recalled {
  font-size: 12px;
  color: #999;
  text-align: center;
  padding: 5px 10px;
  font-style: italic;
}

/* 消息发送动画 - 从右侧滑入 */
.message-send-animation {
  animation: slideInRight 0.4s ease-out;
}

/* 消息接收动画 - 从左侧滑入 */
.message-receive-animation {
  animation: slideInLeft 0.4s ease-out;
}

@keyframes slideInRight {
  0% {
    opacity: 0;
    transform: translateX(30px);
  }
  100% {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes slideInLeft {
  0% {
    opacity: 0;
    transform: translateX(-30px);
  }
  100% {
    opacity: 1;
    transform: translateX(0);
  }
}

/* 发送按钮点击动画 */
.el-button.is-plain:active,
.el-button:active {
  transform: scale(0.95);
  transition: transform 0.1s;
}

/* 引用消息样式 */
.reply-message-box {
  background-color: rgba(255, 255, 255, 0.3);
  border-left: 3px solid #409EFF;
  padding: 8px 10px;
  margin-bottom: 8px;
  border-radius: 4px;
  font-size: 12px;
  max-width: 100%;
}

.reply-user {
  color: #409EFF;
  font-weight: bold;
  margin-bottom: 3px;
}

.reply-content {
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 300px;
}

/* 引用提示框 */
.replying-box {
  display: flex;
  align-items: center;
  padding: 10px;
  background-color: #ecf5ff;
  border-top: 1px solid #b3d8ff;
  border-bottom: 1px solid #b3d8ff;
  gap: 10px;
}

.replying-content {
  font-size: 13px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 400px;
}

/* 搜索高亮样式 */
.search-highlight {
  animation: pulse 1.5s ease-in-out infinite;
  box-shadow: 0 0 0 4px rgba(255, 235, 59, 0.3);
}

@keyframes pulse {
  0%, 100% {
    box-shadow: 0 0 0 4px rgba(255, 235, 59, 0.3);
  }
  50% {
    box-shadow: 0 0 0 8px rgba(255, 235, 59, 0.1);
  }
}

/* 转发标识样式 */
.forward-label {
  font-size: 11px;
  color: #909399;
  margin-bottom: 5px;
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 转发对话框用户项 */
.forward-user-item {
  display: flex;
  align-items: center;
  padding: 12px;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.3s;
  margin-bottom: 5px;
}

.forward-user-item:hover {
  background-color: #f5f7fa;
  transform: translateX(5px);
}

.forward-user-item span {
  font-size: 14px;
  color: #303133;
}
</style>
