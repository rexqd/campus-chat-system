<template>
  <div>
    <div class="main-body-content">
      <div style="display: flex; align-items: flex-start">
        <!-- 左侧群聊列表 -->
        <div style="width: 200px; margin-right: 10px; border: 1px solid #ddd; border-radius: 5px;">
          <div style="padding: 15px 10px; border-bottom: 1px solid #ddd; color: #000; background-color: #eee; display: flex; justify-content: space-between; align-items: center;">
            <span><i class="el-icon-chat-dot-round"></i> 我的群聊</span>
            <el-button v-if="canCreateGroup" size="mini" type="primary" icon="el-icon-plus" circle @click="goCreateGroup" title="创建群聊"></el-button>
          </div>
          <div class="group-list-box">
            <div class="group-list-item" 
                 v-for="group in groupList" 
                 :key="group.id"
                 :class="{active: currentGroupId === group.id}"
                 @click="switchGroup(group.id)">
              <img :src="normalizeGroupAvatarUrl(group.groupAvatar)" @error="onImgError($event, 'group')" style="width: 35px; height: 35px; border-radius: 50%">
              <div style="flex: 1; margin-left: 10px; overflow: hidden;">
                <div style="font-weight: bold; font-size: 14px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">{{ group.groupName }}</div>
                <div style="font-size: 12px; color: #999;">{{ group.description || '暂无描述' }}</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 中间成员列表 -->
        <div style="width: 200px;  margin-right: 10px; border: 1px solid #ddd; border-radius: 5px;">
          <div style="padding: 20px 10px; border-bottom: 1px solid #ddd; color: #000; background-color: #eee; display: flex; justify-content: space-between; align-items: center;">
            <span>{{ currentGroupId === 1 ? '在线用户' : '群成员' }}({{ displayUsers.length }})</span>
            <!-- 群管理按钮（非聊天室就显示） -->
            <el-button v-if="currentGroupId !== 1" size="mini" type="text" icon="el-icon-setting" @click="showGroupManage" title="群管理"></el-button>
            <el-dropdown @command="changeStatus" style="float: right">
              <span class="el-dropdown-link">
                <i :class="getStatusIcon(user.status)" :style="{color: getStatusColor(user.status)}"></i>
              </span>
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item command="ONLINE">
                  <i class="status-dot" style="color: #67C23A"></i> 在线
                </el-dropdown-item>
                <el-dropdown-item command="BUSY">
                  <i class="status-dot" style="color: #E6A23C"></i> 忙碌
                </el-dropdown-item>
                <el-dropdown-item command="INVISIBLE">
                  <i class="status-dot" style="color: #909399"></i> 隐身
                </el-dropdown-item>
                <el-dropdown-item command="OFFLINE">
                  <i class="status-dot" style="color: #F56C6C"></i> 离线
                </el-dropdown-item>
              </el-dropdown-menu>
            </el-dropdown>
          </div>
          <div class="user-list-box">
            <div class="user-list-item" v-for="(item, index) in displayUsers" :key="index">
              <div style="position: relative; display: inline-block">
                <img :src="normalizeAvatarUrl(item.avatar, item.role, item.name)" @error="onImgError($event, 'user')" style="width: 30px; height: 30px; border-radius: 50%">
                <i :class="getStatusIcon(item.status)" 
                   :style="{color: getStatusColor(item.status), position: 'absolute', bottom: '0', right: '0', fontSize: '10px', backgroundColor: '#fff', borderRadius: '50%'}"></i>
              </div>
              <span style="margin-left: 10px">{{ item.name }}</span>
            </div>
          </div>
        </div>

        <!--  右侧聊天区域  -->
        <div style="width: 50%; border: 1px solid #ddd; border-radius: 5px; background-color: #f1f1f1;">
          <div style="padding: 20px 0; text-align: center; border-bottom: 1px solid #ddd; color: #000; background-color: #eee; display: flex; align-items: center; justify-content: space-between; padding: 0 15px;">
            <span>{{ currentGroupName }}</span>
            <div>
              <el-button
                v-if="currentGroupId"
                size="mini"
                type="primary"
                icon="el-icon-download"
                @click="exportGroupChat"
                style="margin-right: 5px">
                导出记录
              </el-button>
              <!-- 签到按钮（非默认聊天室显示） -->
              <el-button v-if="currentGroupId !== 1" size="mini" type="info" icon="el-icon-date" @click="showSignDialog" style="margin-right: 5px">签到</el-button>
              <!-- 投票按钮（非聊天室显示） -->
              <el-button v-if="currentGroupId !== 1" size="mini" type="success" icon="el-icon-s-data" @click="showVoteDialog" title="群投票" style="margin-right: 5px"></el-button>
              <!-- 公告按钮（非聊天室显示） -->
              <el-button v-if="currentGroupId !== 1" size="mini" type="warning" icon="el-icon-bell" @click="$refs.groupAnnouncements.open()" title="群公告"></el-button>
            </div>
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
              <div style="display: flex; flex-direction: row-reverse; align-items: flex-start; margin-bottom: 15px;" v-if="item.name === user.name">
                <img :src="normalizeAvatarUrl(item.avatar, null, item.name)" @error="onImgError($event, 'user')" alt="" style="width: 40px; height: 40px; border-radius: 50%; margin-left: 10px">
                <!-- 撤回消息显示 -->
                <div v-if="item.recalled === 1" class="im-message im-message-recalled">您撤回了一条消息</div>
                <!-- 正常消息 -->
                <div v-else class="message-wrapper message-wrapper-right" @mouseenter="showActions(item)" @mouseleave="hideActions(item)">
                  <!-- 转发标识 -->
                  <div v-if="item.forwarded === 1" class="forward-label">
                    <i class="el-icon-share"></i> 转发自 {{ item.forwardFrom }}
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
                  <el-image style="width: 200px; border-radius: 5px" :src="getImageUrl(item.content)" alt="" :preview-src-list="[getImageUrl(item.content)]" @load="scrollToBottom"></el-image>
                </div>
                  <div class="im-message im-message-download" v-if="item.type === 'file'"
                       @click="download(item.content)">
                    <div><i class="el-icon-folder-opened"></i>
                      <span>{{ item.content.substring(item.content.indexOf('-') + 1) }}</span>
                    </div>
                  </div>
                  <!-- 撤回和引用按钮 -->
                  <div v-if="item.showActions" class="message-actions">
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
              <div style="display: flex; align-items: flex-start; margin-bottom: 15px;" v-else>
                <img :src="normalizeAvatarUrl(item.avatar, null, item.name)" @error="onImgError($event, 'user')" alt="" style="width: 40px; height: 40px; border-radius: 50%; margin-right: 10px">
                <div>
                  <div style="color: #888; font-size: 12px; margin-bottom: 5px;">{{ item.name }}</div>
                  <!-- 撤回消息显示 -->
                  <div v-if="item.recalled === 1" class="im-message im-message-recalled">
                    {{ item.name }}撤回了一条消息
                  </div>
                  <!-- 正常消息 -->
                  <div v-else class="message-wrapper" @mouseenter="showActions(item)" @mouseleave="hideActions(item)">
                    <!-- 转发标识 -->
                    <div v-if="item.forwarded === 1" class="forward-label">
                      <i class="el-icon-share"></i> 转发自 {{ item.forwardFrom }}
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
                    <el-image style="width: 200px; border-radius: 5px" :src="getImageUrl(item.content)" alt=""
                              :preview-src-list="[getImageUrl(item.content)]"
                              @load="scrollToBottom"></el-image>
                  </div>
                    <div class="im-message im-message-download" v-if="item.type === 'file'"
                         @click="download(item.content)">
                      <div><i class="el-icon-folder-opened"></i>
                        <span>{{ item.content.substring(item.content.indexOf('-') + 1) }}</span>
                      </div>
                    </div>
                    <!-- 引用按钮 -->
                    <div v-if="item.showActions" class="message-actions">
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
                <i class="el-icon-chat-dot-round"></i> 引用 {{ replyingMessage.name }} 的消息
              </div>
              <div class="replying-content" v-text="plainText(replyingMessage.content)"></div>
            </div>
            <i class="el-icon-close" @click="cancelReply" style="cursor: pointer; font-size: 18px; color: #999"></i>
          </div>

          <!-- 输入区域 -->
          <div style="padding: 10px 5px; border-top: 1px solid #ddd; display: flex; align-items: center; width: 100%; position: relative;">
            <el-popover placement="top" width="300" trigger="click">
              <div class="emoji-box">
                <span v-for="(item, index) in emojis" :key="index"
                      style="margin-right: 5px; font-size: 20px; cursor: pointer" v-text="item"
                      @click="clickEmoji(item)"></span>
              </div>
              <i slot="reference" class="el-icon-sunny" style="font-size: 22px; color: #666;"></i>
            </el-popover>
            <div style="margin-left: 5px">
              <el-upload :action="uploadUrl" :with-credentials="true" :show-file-list="false" :on-success="handleFile">
                <i class="el-icon-folder-opened" style="font-size: 20px; color: #666;"></i>
              </el-upload>
            </div>
            
            <!-- @用户选择器 -->
            <div v-if="showMentionList" class="mention-list" :style="{left: mentionPosition.left + 'px', bottom: mentionPosition.bottom + 'px'}">
              <div class="mention-item" 
                   v-for="(u, index) in filteredUsers" 
                   :key="index"
                   :class="{active: mentionIndex === index}"
                   @click="selectMention(u)"
                   @mouseenter="mentionIndex = index">
                <img :src="normalizeAvatarUrl(u.avatar, u.role, u.name)" @error="onImgError($event, 'user')" style="width: 24px; height: 24px; border-radius: 50%; margin-right: 8px">
                <span>{{ u.name }}</span>
              </div>
              <div v-if="filteredUsers.length === 0" class="mention-empty">没有找到用户</div>
            </div>
            
            <div id="im-content" 
                 contenteditable 
                 @input="handleInput"
                 @keydown="handleKeydown"
                 @paste="handlePaste"
                 style="flex: 1; background-color: #fff; margin: 0 5px; padding: 10px; border: 1px solid #ddd; border-radius: 2px; outline: none; font-size: 14px;"></div>
            <el-button type="primary" @click="send" style="border: none">发送</el-button>
          </div>
        </div>
        <!--  中间部分结束  -->
      </div>
    </div>

    <!-- 群管理对话框 -->
    <el-dialog title="群管理" :visible.sync="showManageDialog" width="800px">
      <el-tabs>
        <!-- 群设置标签页 -->
        <el-tab-pane label="群设置" v-if="canManageGroup">
          <el-form label-width="100px" style="padding: 20px;">
            <el-form-item label="群名称">
              <el-input v-model="editGroupName" placeholder="请输入群名称" maxlength="30" show-word-limit></el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="updateGroupName" :loading="updating">
                <i class="el-icon-check"></i> 保存修改
              </el-button>
              <el-button @click="cancelEditGroupName">
                <i class="el-icon-close"></i> 取消
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        
        <el-tab-pane label="群成员">
          <el-table :data="groupMembers" style="width: 100%" max-height="400">
            <el-table-column prop="userName" label="姓名" width="120"></el-table-column>
            <el-table-column prop="userRole" label="角色" width="80">
              <template slot-scope="scope">
                <el-tag size="small" :type="scope.row.userRole.toLowerCase() === 'teacher' ? 'success' : 'info'">
                  {{ scope.row.userRole.toLowerCase() === 'teacher' ? '老师' : '学生' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="群内身份" width="100">
              <template slot-scope="scope">
                <el-tag v-if="isGroupCreator(scope.row)" type="danger" size="small">群主</el-tag>
                <el-tag v-else-if="scope.row.isAdmin === 1" type="warning" size="small">管理员</el-tag>
                <el-tag v-else type="info" size="small">成员</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="80">
              <template slot-scope="scope">
                <el-tag v-if="scope.row.isMuted === 1" type="danger" size="small">禁言</el-tag>
                <el-tag v-else type="success" size="small">正常</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280">
              <template slot-scope="scope">
                <!-- 群主可以设置管理员 -->
                <el-button v-if="canSetAdmin(scope.row)" 
                           size="mini" 
                           :type="scope.row.isAdmin === 1 ? 'warning' : 'primary'"
                           @click="toggleAdmin(scope.row)">
                  {{ scope.row.isAdmin === 1 ? '取消管理员' : '设为管理员' }}
                </el-button>
                
                <!-- 老师和管理员可以禁言 -->
                <el-button v-if="canMuteUser(scope.row)" 
                           size="mini" 
                           :type="scope.row.isMuted === 1 ? 'success' : 'danger'"
                           @click="toggleMute(scope.row)">
                  {{ scope.row.isMuted === 1 ? '解除禁言' : '禁言' }}
                </el-button>
                
                <!-- 移除成员 -->
                <el-button v-if="scope.row.userId !== user.id && canManageGroup && !isGroupCreator(scope.row)" 
                           size="mini" 
                           type="danger" 
                           @click="removeMember(scope.row)">
                  移除
                </el-button>
                
                <el-tag v-if="scope.row.userId === user.id" size="small">我自己</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        
        <el-tab-pane label="添加成员" v-if="canManageGroup">
          <el-input v-model="searchKeyword" placeholder="搜索用户" prefix-icon="el-icon-search" style="margin-bottom: 15px"></el-input>
          <el-table :data="availableUsers" style="width: 100%" max-height="400">
            <el-table-column prop="name" label="姓名" width="150"></el-table-column>
            <el-table-column prop="role" label="角色" width="100">
              <template slot-scope="scope">
                <el-tag size="small" :type="scope.row.role && scope.row.role.toLowerCase() === 'teacher' ? 'success' : 'info'">
                  {{ scope.row.role && scope.row.role.toLowerCase() === 'teacher' ? '老师' : '学生' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作">
              <template slot-scope="scope">
                <el-button size="mini" type="primary" @click="addMemberToGroup(scope.row)">
                  添加
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        
        <!-- 群文件共享区 -->
        <el-tab-pane label="群文件" name="files">
          <group-files-panel
            ref="groupFilesPanel"
            :group-id="currentGroupId"
            :user="user"
            :can-manage="canManageGroup"
            @uploaded="handleGroupFileUploaded"
            @deleted="handleGroupFileDeleted" />
        </el-tab-pane>
      </el-tabs>
      
      <div slot="footer" class="dialog-footer">
        <el-button v-if="!canManageGroup" type="warning" @click="quitGroup">退出群聊</el-button>
        <el-button @click="showManageDialog = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 转发对话框 -->
    <el-dialog title="转发消息" :visible.sync="forwardDialogVisible" width="500px">
      <div style="max-height: 400px; overflow-y: auto;">
        <div style="margin-bottom: 10px; color: #666; font-size: 13px;">
          <i class="el-icon-info"></i> 选择转发到：
        </div>
        
        <!-- 用户和群组列表 -->
        <el-collapse accordion>
          <el-collapse-item title="群组" name="1">
            <div class="forward-user-item" v-for="item in groupList" :key="item.id" @click="selectForwardTarget('group', item)">
              <img :src="normalizeGroupAvatarUrl(item.groupAvatar)" @error="onImgError($event, 'group')" style="width: 35px; height: 35px; border-radius: 50%; margin-right: 10px;">
              <span>{{ item.groupName }}</span>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="forwardDialogVisible = false">取 消</el-button>
      </span>
    </el-dialog>

    <group-announcements-panel
      ref="groupAnnouncements"
      :group-id="currentGroupId"
      :user="user"
      :can-manage="canManageGroup" />

    <!-- 群投票对话框 -->
    <el-dialog title="群投票" :visible.sync="voteDialogVisible" width="800px">
      <el-tabs v-model="voteTab">
        <!-- 投票列表 -->
        <el-tab-pane label="投票列表" name="list">
          <div v-if="votes.length === 0" style="text-align: center; padding: 40px; color: #999;">
            <i class="el-icon-s-data" style="font-size: 48px;"></i>
            <div style="margin-top: 10px;">暂无投票</div>
          </div>
          <div v-else style="max-height: 400px; overflow-y: auto;">
            <div v-for="item in votes" :key="item.id" class="vote-item" @click="showVoteDetail(item.id)">
              <div class="vote-header">
                <div style="display: flex; align-items: center; gap: 10px;">
                  <el-tag v-if="item.status === 0" type="success" size="mini">进行中</el-tag>
                  <el-tag v-else type="info" size="mini">已结束</el-tag>
                  <span class="vote-title">{{ item.title }}</span>
                </div>
                <div v-if="item.creatorId === user.id" style="display: flex; gap: 5px;">
                  <el-button v-if="item.status === 0" size="mini" type="text" icon="el-icon-circle-close" @click.stop="endVote(item.id)">结束</el-button>
                  <el-button size="mini" type="text" icon="el-icon-delete" @click.stop="deleteVote(item.id)" style="color: #f56c6c;">删除</el-button>
                </div>
              </div>
              <div class="vote-description" v-if="item.description">{{ item.description }}</div>
              <div class="vote-footer">
                <span><i class="el-icon-user"></i> {{ item.creatorName }}</span>
                <span><i class="el-icon-time"></i> {{ item.createTime }}</span>
                <span v-if="item.endTime"><i class="el-icon-alarm-clock"></i> 截止: {{ item.endTime }}</span>
              </div>
            </div>
          </div>
        </el-tab-pane>
        
        <!-- 发起投票 -->
        <el-tab-pane label="发起投票" name="create">
          <el-form :model="voteForm" label-width="100px">
            <el-form-item label="投票标题">
              <el-input v-model="voteForm.title" placeholder="请输入投票标题" maxlength="100" show-word-limit></el-input>
            </el-form-item>
            <el-form-item label="投票描述">
              <el-input type="textarea" v-model="voteForm.description" placeholder="请输入投票描述" :rows="3" maxlength="300" show-word-limit></el-input>
            </el-form-item>
            <el-form-item label="投票类型">
              <el-radio-group v-model="voteForm.voteType">
                <el-radio :label="0">单选</el-radio>
                <el-radio :label="1">多选</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="截止时间">
              <el-date-picker
                v-model="voteForm.endTime"
                type="datetime"
                placeholder="选择截止时间"
                value-format="yyyy-MM-dd HH:mm:ss">
              </el-date-picker>
            </el-form-item>
            <el-form-item label="投票选项">
              <div v-for="(option, index) in voteForm.options" :key="index" style="display: flex; margin-bottom: 10px;">
                <el-input v-model="voteForm.options[index]" :placeholder="`选项 ${index + 1}`" maxlength="100">
                  <el-button slot="append" icon="el-icon-delete" @click="removeOption(index)" v-if="voteForm.options.length > 2"></el-button>
                </el-input>
              </div>
              <el-button size="small" icon="el-icon-plus" @click="addOption">添加选项</el-button>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="submitVoteForm" :loading="voteSubmitting">
                <i class="el-icon-check"></i> 发起投票
              </el-button>
              <el-button @click="cancelVoteForm">
                <i class="el-icon-close"></i> 取消
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <!-- 投票详情对话框 -->
    <el-dialog title="投票详情" :visible.sync="voteDetailVisible" width="600px">
      <div v-if="currentVote">
        <h3>{{ currentVote.vote.title }}</h3>
        <p v-if="currentVote.vote.description" style="color: #666; margin: 10px 0;">{{ currentVote.vote.description }}</p>
        <el-tag :type="currentVote.vote.status === 0 ? 'success' : 'info'" size="small">
          {{ currentVote.vote.status === 0 ? '进行中' : '已结束' }}
        </el-tag>
        <el-tag type="info" size="small" style="margin-left: 10px;">
          {{ currentVote.vote.voteType === 0 ? '单选' : '多选' }}
        </el-tag>
        <div style="margin-top: 20px;">
          <div style="color: #999; font-size: 12px; margin-bottom: 10px;">总投票数：{{ currentVote.totalVotes }}</div>
          
          <!-- 已投票 -->
          <div v-if="currentVote.userVoted">
            <el-alert title="你已经投过票了" type="success" :closable="false"></el-alert>
            <div v-for="option in currentVote.options" :key="option.id" style="margin: 10px 0;">
              <div style="display: flex; justify-content: space-between; margin-bottom: 5px;">
                <span>{{ option.optionText }}</span>
                <span>{{ option.voteCount }} 票 ({{ getVotePercent(option.voteCount) }}%)</span>
              </div>
              <el-progress :percentage="getVotePercent(option.voteCount)" 
                          :color="currentVote.userChoice && currentVote.userChoice.includes(String(option.id)) ? '#67C23A' : '#409EFF'"></el-progress>
            </div>
          </div>
          
          <!-- 未投票 -->
          <div v-else-if="currentVote.vote.status === 0">
            <el-checkbox-group v-if="currentVote.vote.voteType === 1" v-model="selectedOptions">
              <el-checkbox v-for="option in currentVote.options" :key="option.id" :label="option.id" style="display: block; margin: 10px 0;">
                {{ option.optionText }}
              </el-checkbox>
            </el-checkbox-group>
            <el-radio-group v-else v-model="selectedOption">
              <el-radio v-for="option in currentVote.options" :key="option.id" :label="option.id" style="display: block; margin: 10px 0;">
                {{ option.optionText }}
              </el-radio>
            </el-radio-group>
            <el-button type="primary" @click="submitVote" style="margin-top: 15px;">提交投票</el-button>
          </div>
          
          <!-- 已结束，显示统计 -->
          <div v-else>
            <div v-for="option in currentVote.options" :key="option.id" style="margin: 10px 0;">
              <div style="display: flex; justify-content: space-between; margin-bottom: 5px;">
                <span>{{ option.optionText }}</span>
                <span>{{ option.voteCount }} 票 ({{ getVotePercent(option.voteCount) }}%)</span>
              </div>
              <el-progress :percentage="getVotePercent(option.voteCount)"></el-progress>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 课堂签到对话框 -->
    <el-dialog title="课堂签到" :visible.sync="signDialogVisible" width="760px">
      <el-tabs v-model="signTab">
        <el-tab-pane label="签到列表" name="list">
          <div v-if="currentSignTask" style="padding: 12px; background: #f5f7fa; border-radius: 6px; margin-bottom: 12px;">
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <div>
                <div style="font-weight: bold; font-size: 16px;">{{ currentSignTask.title }}</div>
                <div style="font-size: 12px; color: #666; margin-top: 4px;">
                  发起人：{{ currentSignTask.creatorName }} ｜ 截止：{{ currentSignTask.endTime }}
                </div>
                <div v-if="currentSignTask.locationRequired === 1" style="font-size: 12px; color: #409EFF; margin-top: 4px;">
                  位置签到：{{ formatSignLocation(currentSignTask) }}
                </div>
              </div>
              <div style="display: flex; align-items: center; gap: 8px;">
                <el-tag type="success" v-if="currentSignTask.status === 0">进行中</el-tag>
                <el-tag type="info" v-else>已结束</el-tag>
                <el-button size="mini" type="primary" @click="checkInSign(currentSignTask.id)"
                           v-if="currentSignTask.status === 0 && currentSignResult && currentSignResult.currentUserNeedSign && !currentSignResult.currentUserSigned">
                  我来签到
                </el-button>
                <el-button size="mini" @click="loadSignResult(currentSignTask.id)">查看统计</el-button>
                <el-button size="mini" type="danger" @click="endSignTask(currentSignTask.id)"
                           v-if="canLaunchSign && currentSignTask.status === 0">结束签到</el-button>
              </div>
            </div>
            <div style="margin-top: 6px; color: #67C23A; font-size: 13px;"
                 v-if="currentSignResult && currentSignResult.currentUserSigned">
              您已完成本次签到
            </div>
            <div style="margin-top: 6px; color: #909399; font-size: 13px;"
                 v-if="currentSignResult && !currentSignResult.currentUserNeedSign">
              您当前无需签到（发起人/老师/管理员/AI助手）
            </div>
          </div>

          <div v-if="currentSignResult" style="margin-bottom: 12px;">
            <el-alert :closable="false" type="info"
                      :title="`应到 ${currentSignResult.totalMembers} 人，已签到 ${currentSignResult.signedCount} 人，未签到 ${currentSignResult.totalMembers - currentSignResult.signedCount} 人`">
            </el-alert>
            <div style="margin-top: 8px; font-size: 13px; color: #606266;"
                 v-if="currentSignTask && currentSignTask.locationRequired === 1">
              位置有效签到：{{ currentSignResult.locationValidCount || 0 }} 人
            </div>
            <div style="margin-top: 8px;" v-if="currentSignResult.unsignedUsers && currentSignResult.unsignedUsers.length > 0">
              <div style="font-size: 13px; color: #606266; margin-bottom: 6px;">未签到名单：</div>
              <el-tag v-for="u in currentSignResult.unsignedUsers" :key="u.userId" size="mini" style="margin-right: 6px; margin-bottom: 6px;">
                {{ u.userName }}
              </el-tag>
            </div>
          </div>

          <el-table :data="signTasks" style="width: 100%" max-height="320">
            <el-table-column prop="title" label="签到标题" min-width="180"></el-table-column>
            <el-table-column prop="creatorName" label="发起人" width="120"></el-table-column>
            <el-table-column prop="endTime" label="截止时间" min-width="160"></el-table-column>
            <el-table-column label="状态" width="100">
              <template slot-scope="scope">
                <el-tag size="mini" :type="scope.row.status === 0 ? 'success' : 'info'">
                  {{ scope.row.status === 0 ? '进行中' : '已结束' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template slot-scope="scope">
                <el-button size="mini" type="text" @click="loadSignResult(scope.row.id)">统计</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="发起签到" name="create" v-if="canLaunchSign">
          <el-form :model="signForm" label-width="100px">
            <el-form-item label="签到标题">
              <el-input v-model="signForm.title" placeholder="例如：第5周软件工程课堂签到" maxlength="100" show-word-limit></el-input>
            </el-form-item>
            <el-form-item label="截止时间">
              <el-date-picker
                v-model="signForm.endTime"
                type="datetime"
                placeholder="选择截止时间"
                value-format="yyyy-MM-dd HH:mm:ss">
              </el-date-picker>
            </el-form-item>
            <el-form-item label="位置签到">
              <el-switch
                v-model="signForm.locationRequired"
                :active-value="1"
                :inactive-value="0"
                active-text="开启"
                inactive-text="关闭">
              </el-switch>
            </el-form-item>
            <template v-if="signForm.locationRequired === 1">
              <el-form-item label="签到地点">
                <el-input v-model="signForm.locationName" placeholder="例如：A教学楼3层 / 机房301"></el-input>
              </el-form-item>
              <el-form-item label="签到半径(米)">
                <el-input-number v-model="signForm.radiusMeter" :min="30" :max="2000" :step="10"></el-input-number>
              </el-form-item>
              <el-form-item label="经纬度">
                <div style="display: flex; gap: 8px; align-items: center; flex-wrap: wrap;">
                  <el-input v-model.number="signForm.latitude" placeholder="纬度(如 31.2304)" style="width: 220px;"></el-input>
                  <el-input v-model.number="signForm.longitude" placeholder="经度(如 121.4737)" style="width: 220px;"></el-input>
                  <el-button size="mini" @click="pickCurrentLocationForSign">使用当前位置</el-button>
                </div>
                <div style="font-size: 12px; color: #909399; margin-top: 4px;">
                  位置无需非常精准，建议半径设置为 80~200 米
                </div>
              </el-form-item>
            </template>
            <el-form-item>
              <el-button type="primary" :loading="signSubmitting" @click="submitSignTask">发起签到</el-button>
              <el-button @click="resetSignForm">重置</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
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
import defaultGroupAvatar from "@/assets/avatars/group.svg";
import { API_BASE_URL } from "@/utils/config";
import { createAuthenticatedWebSocket, downloadBlob, normalizeStoredFileUrl, plainText as toPlainText } from "@/utils/chat";
import defaultChatAvatar from "@/assets/avatars/chat.svg";
import GroupAnnouncementsPanel from "@/components/GroupAnnouncementsPanel.vue";
import GroupFilesPanel from "@/components/GroupFilesPanel.vue";
import { readUser, writeUser } from "@/utils/session";

let client
export default {
  components: { GroupAnnouncementsPanel, GroupFilesPanel },
  data() {
    return {
      defaultUserAvatar,
      defaultTeacherAvatar,
      defaultAiAvatar,
      defaultGroupAvatar,
      uploadUrl: API_BASE_URL + '/files/upload',
      defaultChatAvatar,
      user: {},
      permission: [],
      emojis: [],
      messages: [],
      users: [],
      groupMembers: [],  // 当前群聊的成员列表
      showManageDialog: false,  // 是否显示群管理对话框
      allUsers: [],  // 所有用户列表（用于添加成员）
      editGroupName: '',  // 编辑中的群名称
      updating: false,  // 是否正在更新群名称
      searchKeyword: '',  // 搜索关键词
      searchResults: [],  // 搜索结果
      currentSearchIndex: -1,  // 当前搜索结果索引
      replyingMessage: null,  // 当前引用的消息
      showMentionList: false,  // 是否显示@选择列表
      mentionKeyword: '',  // @后输入的关键词
      mentionIndex: 0,  // 当前选中的@用户索引
      mentionPosition: { left: 0, bottom: 50 },  // @列表位置
      mentionedUsers: [],  // 当前消息中被@的用户
      groupList: [],  // 群聊列表
      currentGroupId: 1,  // 当前群聊ID，默认为1（聊天室）
      currentGroupName: '聊天室',  // 当前群聊名称
      forwardDialogVisible: false,  // 转发对话框显示
      forwardingMessage: null,  // 当前要转发的消息
      voteDialogVisible: false,  // 投票对话框显示
      voteTab: 'list',  // 投票标签页
      votes: [],  // 投票列表
      voteForm: {  // 投票表单
        title: '',
        description: '',
        voteType: 0,  // 0-单选 1-多选
        endTime: null,
        options: ['', '']  // 默认2个选项
      },
      voteSubmitting: false,  // 是否正在提交投票
      voteDetailVisible: false,  // 投票详情对话框
      currentVote: null,  // 当前查看的投票
      selectedOption: null,  // 单选选项
      selectedOptions: [],  // 多选选项
      signDialogVisible: false, // 签到对话框
      signTab: 'list', // 签到标签页
      signTasks: [], // 签到任务列表
      currentSignTask: null, // 当前进行中的签到
      currentSignResult: null, // 当前签到统计
      signForm: {
        title: '',
        endTime: null,
        locationRequired: 0,
        locationName: '',
        latitude: null,
        longitude: null,
        radiusMeter: 100
      },
      signSubmitting: false // 发起签到loading
    }
  },
  computed: {
    // 过滤出匹配的用户列表（从群成员中过滤）
    filteredUsers() {
      if (!this.mentionKeyword) {
        return this.displayUsers
      }
      return this.displayUsers.filter(u => 
        u.name.toLowerCase().includes(this.mentionKeyword.toLowerCase())
      )
    },
    // 显示的用户列表：群成员 + 在线状态
    displayUsers() {
      // 如果是默认聊天室（ID=1），显示所有在线用户 + AI助手
      if (this.currentGroupId === 1) {
        // 确保AI助手在列表中
        const hasAI = this.users.some(u => u.name === 'AI助手')
        if (!hasAI) {
          return [...this.users, {
            name: 'AI助手',
            avatar: this.defaultAiAvatar,
            status: 'ONLINE'
          }]
        }
        return this.users
      }
      
      // 其他群聊：将群成员和在线用户合并，添加在线状态
      return this.groupMembers.map(member => {
        // 如果是AI助手，直接返回固定信息
        if (member.userName === 'AI助手') {
          return {
            id: 0,
            name: 'AI助手',
            avatar: this.defaultAiAvatar,
            status: 'ONLINE',
            role: 'AI'
          };
        }
        
        // 查找该成员是否在线
        const onlineUser = this.users.find(u => u.name === member.userName)
        return {
          id: member.userId,
          name: member.userName,
          avatar: onlineUser ? onlineUser.avatar : this.defaultUserAvatar,
          status: onlineUser ? onlineUser.status : 'OFFLINE',
          role: member.userRole
        }
      })
    },
    // 判断是否可以创建群聊（只有admin和teacher）
    canCreateGroup() {
      const role = this.user.role ? this.user.role.toLowerCase() : '';
      return role === 'admin' || role === 'teacher';
    },
    // 判断是否可以管理群聊（是创建者或admin）
    canManageGroup() {
      const currentGroup = this.groupList.find(g => g.id === this.currentGroupId);
      if (!currentGroup) return false;
      const role = this.user.role ? this.user.role.toLowerCase() : '';
      return currentGroup.creatorId === this.user.id || role === 'admin';
    },
    // 判断是否可发起签到（老师/管理员）
    canLaunchSign() {
      const role = this.user.role ? this.user.role.toLowerCase() : ''
      return role === 'admin' || role === 'teacher'
    },
    // 可添加的用户列表（排除已在群中的）
    availableUsers() {
      const memberIds = this.groupMembers.map(m => m.userId);
      let users = this.allUsers.filter(u => !memberIds.includes(u.id));
      
      // 添加AI助手到列表（如果AI助手不在群中）
      const hasAI = this.groupMembers.some(m => m.userName === 'AI助手');
      if (!hasAI) {
        users.push({
          id: 0, // AI助手没有真实ID
          name: 'AI助手',
          role: 'AI',
          avatar: this.defaultAiAvatar
        });
      }
      
      // 根据搜索关键词过滤
      if (this.searchKeyword) {
        users = users.filter(u => u.name.includes(this.searchKeyword));
      }
      return users;
    }
  },
  // 页面加载的时候，做一些事情，在created里面
  mounted() {
    this.emojis = emojis.split(',')
    this.user = readUser() || {}
    
    // 初始化用户状态
    if (!this.user.status) {
      this.user.status = 'ONLINE'
    }

    createAuthenticatedWebSocket(request, 'imserver').then(socket => {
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
        // 处理文件上传通知
        if (json.type === 'fileUpload') {
          if (json.groupId === this.currentGroupId) {
            // 如果群管理对话框是打开的，刷新文件列表
            if (this.showManageDialog) {
              this.loadGroupFiles()
            }
            // 显示通知
            if (json.uploader !== this.user.name) {
              this.$message.info(`${json.uploader} 上传了文件: ${json.fileName}`)
            }
          }
          return
        }
        // 处理文件删除通知
        if (json.type === 'fileDelete') {
          if (json.groupId === this.currentGroupId) {
            // 如果群管理对话框是打开的，刷新文件列表
            if (this.showManageDialog) {
              this.loadGroupFiles()
            }
          }
          return
        }
        if (json.name && json.content) {  // 聊天消息
          // 只显示当前群聊的消息
          if (json.groupId === this.currentGroupId) {
            // 检查是否被@
            if (json.mentionedUsers && json.mentionedUsers.includes(this.user.name)) {
              this.$notify({
                title: '@提醒',
                message: `${json.name} 在群聊中@了你`,
                type: 'warning',
                duration: 3000
              })
            }
            
            // 如果不是自己发的消息，发送通知
            if (json.name !== this.user.name) {
              // 获取群名称
              const group = this.groupList.find(g => g.id === json.groupId)
              const groupName = group ? group.groupName : '群聊'
              
              // 发送通知
              notifyUtil.notify(
                `${groupName} - ${json.name}`,
                json.content.replace(/<[^>]*>/g, '').substring(0, 50),  // 去除HTML标签，只显示前50个字符
                {
                  icon: this.normalizeAvatarUrl(json.avatar, null, json.name)
                }
              )
            }
            
            this.messages.push(json)
            this.scrollToBottom()  // 滚动页面到最底部
          }
        }
        if (json.users && json.users.length) {
          this.users = json.users
          // 添加AI助手到用户列表
          const hasAI = this.users.some(u => u.name === 'AI助手')
          if (!hasAI) {
            this.users.push({
              name: 'AI助手',
              avatar: this.defaultAiAvatar,
              status: 'ONLINE'
            })
          }
          console.log('onmessage', this.users)
        }
      }
    }
    }).catch(error => this.$message.error(error.message || '无法建立聊天连接'))
    // 加载聊天数据
    this.load()
    // 加载群聊列表
    this.loadGroupList()

    // 初始化时添加AI助手到用户列表
    this.users.push({
      name: 'AI助手',
      avatar: this.defaultAiAvatar,
      status: 'ONLINE'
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

      // Detect roles by name (AI assistant messages/members often only carry name)
      const isAi = lowerRole === "ai" || lowerName === "ai助手" || lowerName === "ai";
      const isTeacherOrAdmin = lowerRole === "teacher" || lowerRole === "admin";

      // If missing, fall back by role
      if (!raw) {
        if (isAi) return this.defaultAiAvatar;
        if (isTeacherOrAdmin) return this.defaultTeacherAvatar;
        return this.defaultUserAvatar;
      }

      // If external icons are not reachable, map to local defaults
      if (raw.includes("img.icons8.com")) {
        if (raw.includes("chatbot")) return this.defaultAiAvatar;
        if (raw.includes("teacher")) return this.defaultTeacherAvatar;
        if (raw.includes("chat.png")) return this.defaultChatAvatar;
        if (raw.includes("group.png") || raw.includes("group")) return this.defaultGroupAvatar;
        return this.defaultUserAvatar;
      }

      return normalizeStoredFileUrl(raw);
    },
    normalizeGroupAvatarUrl(groupAvatar) {
      const raw = (groupAvatar || "").toString().trim();
      if (!raw) return this.defaultGroupAvatar;
      if (raw.includes("img.icons8.com")) {
        if (raw.includes("chat.png")) return this.defaultChatAvatar;
        return this.defaultGroupAvatar;
      }
      return normalizeStoredFileUrl(raw);
    },
    onImgError(e, kind) {
      if (!e || !e.target) return;
      if (kind === "ai") e.target.src = this.defaultAiAvatar;
      else if (kind === "teacher") e.target.src = this.defaultTeacherAvatar;
      else if (kind === "group") e.target.src = this.defaultGroupAvatar;
      else if (kind === "chat") e.target.src = this.defaultChatAvatar;
      else e.target.src = this.defaultUserAvatar;
    },
    // 加载群聊列表
    loadGroupList() {
      request.get('/chatGroup/list').then(res => {
        if (res.code === '0') {
          this.groupList = res.data
          // 如果有群聊，设置默认选中第一个
          if (this.groupList.length > 0) {
            this.currentGroupId = this.groupList[0].id
            this.currentGroupName = this.groupList[0].groupName
            // 加载第一个群聊的成员
            this.loadGroupMembers(this.currentGroupId)
          }
        }
      })
    },
    // 加载当前群聊的成员列表
    loadGroupMembers(groupId) {
      request.get(`/chatGroup/members/${groupId}`).then(res => {
        if (res.code === '0') {
          this.groupMembers = res.data
        }
      })
    },
    // 切换群聊
    switchGroup(groupId) {
      if (this.currentGroupId === groupId) return
      
      this.currentGroupId = groupId
      const group = this.groupList.find(g => g.id === groupId)
      if (group) {
        this.currentGroupName = group.groupName
      }
      
      // 重新加载当前群聊的消息
      this.messages = []
      this.load()
      
      // 加载当前群聊的成员
      this.loadGroupMembers(groupId)

      // 切群时重置签到上下文
      this.currentSignTask = null
      this.currentSignResult = null
      this.signTasks = []
      
      this.$message.success(`已切换到 ${this.currentGroupName}`)
    },
    // 跳转到创建群聊页面
    goCreateGroup() {
      this.$router.push('/createGroup')
    },
    // 显示群管理对话框
    showGroupManage() {
      // 初始化编辑的群名称
      const currentGroup = this.groupList.find(g => g.id === this.currentGroupId);
      if (currentGroup) {
        this.editGroupName = currentGroup.groupName;
      }
      
      // 加载所有用户（用于添加成员）
      request.get('/user').then(res => {
        if (res.code === '0') {
          this.allUsers = res.data.filter(u => {
            const role = u.role ? u.role.toLowerCase() : '';
            return role === 'student' || role === 'teacher';
          });
          this.showManageDialog = true;
        }
      });
      
      // 加载群文件
      this.loadGroupFiles();
    },
    // 添加成员
    addMemberToGroup(user) {
      // 如果是AI助手，特殊处理
      if (user.name === 'AI助手') {
        request.post('/chatGroup/addMember', {
          groupId: this.currentGroupId,
          userId: 0, // AI助手的ID设为0
          userName: 'AI助手',
          userRole: 'AI'
        }).then(res => {
          if (res.code === '0') {
            this.$message.success('已添加 AI助手 到群聊');
            this.loadGroupMembers(this.currentGroupId);
          } else {
            this.$message.error(res.msg);
          }
        });
        return;
      }
      
      // 普通用户
      request.post('/chatGroup/addMember', {
        groupId: this.currentGroupId,
        userId: user.id,
        userName: user.name,
        userRole: user.role
      }).then(res => {
        if (res.code === '0') {
          this.$message.success(`已添加 ${user.name} 到群聊`);
          this.loadGroupMembers(this.currentGroupId);
        } else {
          this.$message.error(res.msg);
        }
      });
    },
    // 移除成员
    removeMember(member) {
      this.$confirm(`确定要移除 ${member.userName} 吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.delete(`/chatGroup/removeMember/${this.currentGroupId}/${member.userId}`).then(res => {
          if (res.code === '0') {
            this.$message.success('移除成功');
            this.loadGroupMembers(this.currentGroupId);
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    // 退出群聊
    quitGroup() {
      this.$confirm('确定要退出该群聊吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.delete(`/chatGroup/removeMember/${this.currentGroupId}/${this.user.id}`).then(res => {
          if (res.code === '0') {
            this.$message.success('已退出群聊');
            this.showManageDialog = false;
            this.loadGroupList(); // 重新加载群聊列表
          } else {
            this.$message.error(res.msg);
          }
        });
      }).catch(() => {});
    },
    // 更新群名称
    updateGroupName() {
      if (!this.editGroupName || this.editGroupName.trim() === '') {
        this.$message.warning('群名称不能为空');
        return;
      }
      
      this.updating = true;
      request.put(`/chatGroup/updateName/${this.currentGroupId}`, null, {
        params: {
          groupName: this.editGroupName.trim()
        }
      }).then(res => {
        if (res.code === '0') {
          this.$message.success('群名称修改成功');
          // 更新本地数据
          const currentGroup = this.groupList.find(g => g.id === this.currentGroupId);
          if (currentGroup) {
            currentGroup.groupName = this.editGroupName.trim();
            this.currentGroupName = this.editGroupName.trim();
          }
          this.showManageDialog = false;
        } else {
          this.$message.error(res.msg || '修改失败');
        }
      }).catch(err => {
        console.error('更新群名称失败:', err);
        this.$message.error('更新失败，请稍后重试');
      }).finally(() => {
        this.updating = false;
      });
    },
    // 取消编辑群名称
    cancelEditGroupName() {
      const currentGroup = this.groupList.find(g => g.id === this.currentGroupId);
      if (currentGroup) {
        this.editGroupName = currentGroup.groupName;
      }
    },
    download(file) {
      // 构建完整的下载URL
      request.get('/files/download', { params: { fileName: file }, responseType: 'blob' }).then(blob => {
        downloadBlob(blob, file.substring(file.indexOf('-') + 1))
      })
    },
    exportGroupChat() {
      if (!this.currentGroupId) {
        this.$message.warning('请先选择群聊')
        return
      }
      request.get('/export/chat/group', {
        params: { groupId: this.currentGroupId },
        responseType: 'blob'
      }).then(blob => {
        downloadBlob(blob, `group-${this.currentGroupId}-${this.currentGroupName}.txt`)
        this.$message.success('群聊记录导出成功')
      }).catch(() => {
        this.$message.error('导出失败，请稍后重试')
      })
    },
    // 获取图片完整URL
    getImageUrl(fileName) {
      // 如果已经是完整URL，直接返回
      if (fileName.startsWith('http://') || fileName.startsWith('https://')) {
        return fileName;
      }
      // 否则拼接完整URL
      return `${API_BASE_URL}/files/public/${fileName}`;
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
    handleFile(file) {
      if (client) {
        let message = {
          name: this.user.name, 
          content: file.data, 
          avatar: this.user.avatar,
          groupId: this.currentGroupId  // 添加群聊ID
        }
        let extName = file.data.substring(file.data.lastIndexOf('.') + 1)
        if (['png', 'jpg', 'jpeg', 'gif', 'bmp', 'tiff', 'svg', 'webp'].includes(extName)) {
          message.type = 'img'
        } else {
          message.type = 'file'
        }
        client.send(JSON.stringify(message))
      }
    },
    load() {
      request.get('/imGroup', {
        params: { groupId: this.currentGroupId }
      }).then(res => {
        if (res.code === '0') {
          this.messages = res.data
          this.scrollToBottom()  // 滚动条滚动到最底部
          if (this.messages.length === 0) {
            this.$message.success('欢迎进入 ' + this.currentGroupName)
          }
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    send() {
      // 检查是否被禁言
      const currentMember = this.groupMembers.find(m => m.userId === this.user.id)
      if (currentMember && currentMember.isMuted === 1) {
        this.$message.error('你已被禁言，无法发送消息')
        return
      }
      
      let inputBox = document.getElementById('im-content')
      const content = inputBox.innerText.trim()
      if (!content) {
        this.$notify.error('请输入聊天内容')
        return
      }
      if (!client || client.readyState !== WebSocket.OPEN) {
        this.$message.error('聊天连接尚未就绪，请稍后重试')
        return
      }
      if (client) {
        let message = {
          name: this.user.name, 
          content: content, 
          avatar: this.user.avatar, 
          type: 'text',
          groupId: this.currentGroupId  // 添加群聊ID
        }
        // 如果有引用消息，添加引用信息
        if (this.replyingMessage) {
          message.replyId = this.replyingMessage.id
          message.replyContent = this.replyingMessage.content
          message.replyUser = this.replyingMessage.name
        }
        // 如果有@用户，添加@信息
        if (this.mentionedUsers.length > 0) {
          message.mentionedUsers = this.mentionedUsers.join(',')
        }
        client.send(JSON.stringify(message))
        // 清空引用和@信息
        this.replyingMessage = null
        this.mentionedUsers = []
      }
      inputBox.innerHTML = ''  // 清空输入框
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
      })
    },
    getStatusIcon(status) {
      const statusMap = {
        'ONLINE': 'status-dot',
        'OFFLINE': 'status-dot',
        'BUSY': 'status-dot',
        'INVISIBLE': 'status-dot'
      }
      return statusMap[status] || 'status-dot'
    },
    getStatusColor(status) {
      const colorMap = {
        'ONLINE': '#67C23A',    // 绿色
        'OFFLINE': '#F56C6C',   // 红色
        'BUSY': '#E6A23C',      // 黄色
        'INVISIBLE': '#909399'  // 灰色
      }
      return colorMap[status] || '#909399'
    },
    changeStatus(status) {
      // 更新本地用户状态
      this.user.status = status
      writeUser(this.user)
      
      // 通知后端更新状态
      request.post('/user/status', {
        id: this.user.id,
        status: status
      }).then(res => {
        if (res.code === '0') {
          this.$message.success('状态已更新为: ' + this.getStatusText(status))
          // 通过WebSocket广播状态变更
          if (client) {
            client.send(JSON.stringify({
              statusChange: true,
              username: this.user.name,
              status: status
            }))
          }
        }
      })
    },
    getStatusText(status) {
      const textMap = {
        'ONLINE': '在线',
        'OFFLINE': '离线',
        'BUSY': '忙碌',
        'INVISIBLE': '隐身'
      }
      return textMap[status] || '未知'
    },
    // 显示操作按钮
    showActions(item) {
      this.$set(item, 'showActions', true)
    },
    // 隐藏操作按钮
    hideActions(item) {
      this.$set(item, 'showActions', false)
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
    // 处理输入，检测@符号
    handleInput(e) {
      const inputBox = document.getElementById('im-content')
      const text = inputBox.innerText
      
      // 检测最后一个@符号的位置
      const lastAtIndex = text.lastIndexOf('@')
      
      if (lastAtIndex !== -1) {
        // 获取@后面的内容
        const afterAt = text.substring(lastAtIndex + 1)
        // 检查@后是否有空格，如果有空格说明已经结束了@选择
        if (afterAt.indexOf(' ') === -1 && afterAt.indexOf('\n') === -1) {
          this.mentionKeyword = afterAt
          this.showMentionList = true
          this.mentionIndex = 0
          return
        }
      }
      
      this.showMentionList = false
    },
    // 处理键盘事件
    handleKeydown(e) {
      // Ctrl+Enter 发送消息
      if (e.ctrlKey && e.keyCode === 13) {
        e.preventDefault()
        this.send()
        return
      }
      
      if (!this.showMentionList) return
      
      // 上箭头
      if (e.keyCode === 38) {
        e.preventDefault()
        if (this.mentionIndex > 0) {
          this.mentionIndex--
        }
      }
      // 下箭头
      else if (e.keyCode === 40) {
        e.preventDefault()
        if (this.mentionIndex < this.filteredUsers.length - 1) {
          this.mentionIndex++
        }
      }
      // 回车键或Tab键
      else if (e.keyCode === 13 || e.keyCode === 9) {
        if (this.filteredUsers.length > 0) {
          e.preventDefault()
          this.selectMention(this.filteredUsers[this.mentionIndex])
        }
      }
      // ESC键
      else if (e.keyCode === 27) {
        this.showMentionList = false
      }
    },
    // 选择@的用户
    selectMention(user) {
      const inputBox = document.getElementById('im-content')
      let text = inputBox.innerText
      
      // 找到最后一个@符号的位置
      const lastAtIndex = text.lastIndexOf('@')
      
      if (lastAtIndex !== -1) {
        // 替换@及其后面的内容
        const beforeAt = text.substring(0, lastAtIndex)
        inputBox.textContent = `${beforeAt}@${user.name} `
        
        // 记录被@的用户
        if (!this.mentionedUsers.includes(user.name)) {
          this.mentionedUsers.push(user.name)
        }
        
        // 将光标移动到末尾
        this.moveCursorToEnd(inputBox)
      }
      
      this.showMentionList = false
      this.mentionKeyword = ''
      inputBox.focus()
    },
    // 将光标移动到末尾
    moveCursorToEnd(element) {
      const range = document.createRange()
      const selection = window.getSelection()
      range.selectNodeContents(element)
      range.collapse(false)
      selection.removeAllRanges()
      selection.addRange(range)
    },
    // 判断是否可以2分钟内撤回
    canRecall(item) {
      if (!item.time) return false
      const messageTime = new Date(item.time).getTime()
      const now = new Date().getTime()
      const diff = (now - messageTime) / 1000 / 60 // 分钟
      return diff <= 2
    },
    // 撤回消息
    recallMessage(item) {
      this.$confirm('确定要撤回这条消息吗?', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.post('/imGroup/recall/' + item.id).then(res => {
          if (res.code === '0') {
            this.$message.success('撤回成功')
            // 更新本地消息状态
            item.recalled = 1
            this.$set(item, 'showActions', false)
            // 通过WebSocket通知其他人
            if (client) {
              client.send(JSON.stringify({
                type: 'recall',
                id: item.id
              }))
            }
          } else {
            this.$message.error(res.msg)
          }
        })
      }).catch(() => {})
    },
    // 搜索消息
    handleSearch() {
      if (!this.searchKeyword || this.searchKeyword.trim() === '') {
        this.clearSearch()
        return
      }
      
      request.get('/imGroup/search', {
        params: {
          groupId: this.currentGroupId,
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
        
        // 查找对应的DOM元素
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
      if (target.id === this.currentGroupId) {
        this.$message.warning('不能转发到当前群聊')
        return
      }
      
      this.$confirm(`确定转发该消息到 ${target.groupName} 吗?`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }).then(() => {
        this.forwardToGroup(target)
      }).catch(() => {})
    },
    // 转发到群组
    forwardToGroup(group) {
      if (!client) {
        this.$message.error('WebSocket连接异常')
        return
      }
      
      const forwardMsg = {
        name: this.user.name,
        avatar: this.user.avatar,
        content: this.forwardingMessage.content,
        type: this.forwardingMessage.type,
        forwarded: 1,
        forwardFrom: this.forwardingMessage.name,
        forwardMsgId: this.forwardingMessage.id,
        groupId: group.id
      }
      
      client.send(JSON.stringify(forwardMsg))
      this.$message.success(`消息已转发到 ${group.groupName}`)
      this.forwardDialogVisible = false
      this.forwardingMessage = null
    },
    // 加载群文件
    loadGroupFiles() {
      this.$nextTick(() => {
        if (this.$refs.groupFilesPanel) this.$refs.groupFilesPanel.loadFiles()
      })
    },
    handleGroupFileUploaded(file) {
      this.broadcastGroupFileEvent('fileUpload', file && file.fileName)
    },
    handleGroupFileDeleted() {
      this.broadcastGroupFileEvent('fileDelete')
    },
    broadcastGroupFileEvent(type, fileName) {
      if (!client || client.readyState !== WebSocket.OPEN) return
      client.send(JSON.stringify({
        type,
        groupId: this.currentGroupId,
        fileName
      }))
    },
    // 判断是否是群主
    isGroupCreator(member) {
      const currentGroup = this.groupList.find(g => g.id === this.currentGroupId)
      return currentGroup && currentGroup.creatorId === member.userId
    },
    // 判断是否可以设置管理员（只有群主和系统管理员可以）
    canSetAdmin(member) {
      // 不能对自己操作
      if (member.userId === this.user.id) return false
      // 不能对群主操作
      if (this.isGroupCreator(member)) return false
      // 只有群主和admin可以设置管理员
      const currentGroup = this.groupList.find(g => g.id === this.currentGroupId)
      return (currentGroup && currentGroup.creatorId === this.user.id) || this.user.role === 'admin'
    },
    // 判断是否可以禁言（老师和管理员可以）
    canMuteUser(member) {
      // 不能对自己操作
      if (member.userId === this.user.id) return false
      // 不能对群主操作
      if (this.isGroupCreator(member)) return false
      // 只有老师和管理员可以禁言
      const role = this.user.role ? this.user.role.toLowerCase() : ''
      return role === 'admin' || role === 'teacher'
    },
    // 切换管理员身份
    toggleAdmin(member) {
      const action = member.isAdmin === 1 ? '取消管理员' : '设置为管理员'
      this.$confirm(`确定要${action} ${member.userName} 吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.post('/imGroup/setAdmin', {
          groupId: this.currentGroupId,
          userId: member.userId,
          isAdmin: member.isAdmin === 1 ? 0 : 1
        }).then(res => {
          if (res.code === '0') {
            this.$message.success(action + '成功')
            this.loadGroupMembers(this.currentGroupId)
          } else {
            this.$message.error(res.msg)
          }
        })
      }).catch(() => {})
    },
    // 切换禁言状态
    toggleMute(member) {
      const action = member.isMuted === 1 ? '解除禁言' : '禁言'
      this.$confirm(`确定要${action} ${member.userName} 吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.post('/imGroup/setMute', {
          groupId: this.currentGroupId,
          userId: member.userId,
          isMuted: member.isMuted === 1 ? 0 : 1
        }).then(res => {
          if (res.code === '0') {
            this.$message.success(action + '成功')
            this.loadGroupMembers(this.currentGroupId)
          } else {
            this.$message.error(res.msg)
          }
        })
      }).catch(() => {})
    },
    // 显示投票对话框
    showVoteDialog() {
      this.voteDialogVisible = true
      this.voteTab = 'list'
      this.loadVotes()
    },
    // 加载投票列表
    loadVotes() {
      request.get(`/groupVote/list/${this.currentGroupId}`).then(res => {
        if (res.code === '0') {
          this.votes = res.data || []
        }
      }).catch(err => {
        console.error('加载投票失败:', err)
        this.votes = []
      })
    },
    // 添加选项
    addOption() {
      if (this.voteForm.options.length < 10) {
        this.voteForm.options.push('')
      } else {
        this.$message.warning('最多可添加10个选项')
      }
    },
    // 移除选项
    removeOption(index) {
      this.voteForm.options.splice(index, 1)
    },
    // 提交投票表单
    submitVoteForm() {
      if (!this.voteForm.title || !this.voteForm.title.trim()) {
        this.$message.warning('请输入投票标题')
        return
      }
      
      // 验证选项
      const validOptions = this.voteForm.options.filter(opt => opt && opt.trim())
      if (validOptions.length < 2) {
        this.$message.warning('至少需要2个选项')
        return
      }
      
      this.voteSubmitting = true
      request.post('/groupVote/create', {
        groupId: this.currentGroupId,
        title: this.voteForm.title,
        description: this.voteForm.description,
        voteType: this.voteForm.voteType,
        endTime: this.voteForm.endTime,
        options: validOptions
      }).then(res => {
        if (res.code === '0') {
          this.$message.success('投票创建成功')
          this.cancelVoteForm()
          this.loadVotes()
          this.voteTab = 'list'
        } else {
          this.$message.error(res.msg)
        }
      }).finally(() => {
        this.voteSubmitting = false
      })
    },
    // 取消投票表单
    cancelVoteForm() {
      this.voteForm = {
        title: '',
        description: '',
        voteType: 0,
        endTime: null,
        options: ['', '']
      }
    },
    // 查看投票详情
    showVoteDetail(voteId) {
      request.get(`/groupVote/detail/${voteId}`).then(res => {
        if (res.code === '0') {
          this.currentVote = res.data
          this.selectedOption = null
          this.selectedOptions = []
          this.voteDetailVisible = true
        }
      })
    },
    // 提交投票
    submitVote() {
      let optionIds = ''
      if (this.currentVote.vote.voteType === 0) {
        // 单选
        if (!this.selectedOption) {
          this.$message.warning('请选择一个选项')
          return
        }
        optionIds = String(this.selectedOption)
      } else {
        // 多选
        if (this.selectedOptions.length === 0) {
          this.$message.warning('请至少选择一个选项')
          return
        }
        optionIds = this.selectedOptions.join(',')
      }
      
      request.post('/groupVote/submit', {
        voteId: this.currentVote.vote.id,
        optionIds: optionIds
      }).then(res => {
        if (res.code === '0') {
          this.$message.success('投票成功')
          this.voteDetailVisible = false
          this.loadVotes()
          // 重新加载详情显示统计
          this.showVoteDetail(this.currentVote.vote.id)
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    // 结束投票
    endVote(voteId) {
      this.$confirm('确定要结束这个投票吗？结束后将无法再投票', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.post(`/groupVote/end/${voteId}`).then(res => {
          if (res.code === '0') {
            this.$message.success('投票已结束')
            this.loadVotes()
          } else {
            this.$message.error(res.msg)
          }
        })
      }).catch(() => {})
    },
    // 删除投票
    deleteVote(voteId) {
      this.$confirm('确定要删除这个投票吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.delete(`/groupVote/${voteId}`).then(res => {
          if (res.code === '0') {
            this.$message.success('删除成功')
            this.loadVotes()
          } else {
            this.$message.error(res.msg)
          }
        })
      }).catch(() => {})
    },
    // 计算投票百分比
    getVotePercent(voteCount) {
      if (!this.currentVote || this.currentVote.totalVotes === 0) return 0
      return Math.round((voteCount / this.currentVote.totalVotes) * 100)
    },
    // 显示签到对话框
    showSignDialog() {
      this.signDialogVisible = true
      this.signTab = 'list'
      this.loadCurrentSignTask()
      this.loadSignTasks()
    },
    // 加载当前进行中的签到
    loadCurrentSignTask() {
      request.get(`/groupSign/current/${this.currentGroupId}`).then(res => {
        if (res.code === '0') {
          this.currentSignTask = res.data
          if (this.currentSignTask) {
            this.loadSignResult(this.currentSignTask.id)
          } else {
            this.currentSignResult = null
          }
        }
      }).catch(() => {
        this.currentSignTask = null
      })
    },
    // 加载签到任务列表
    loadSignTasks() {
      request.get(`/groupSign/list/${this.currentGroupId}`).then(res => {
        if (res.code === '0') {
          this.signTasks = res.data || []
        }
      }).catch(() => {
        this.signTasks = []
      })
    },
    // 发起签到
    submitSignTask() {
      if (!this.signForm.title || !this.signForm.title.trim()) {
        this.$message.warning('请输入签到标题')
        return
      }
      if (!this.signForm.endTime) {
        this.$message.warning('请选择截止时间')
        return
      }
      if (this.signForm.locationRequired === 1) {
        if (this.signForm.latitude === null || this.signForm.longitude === null) {
          this.$message.warning('已开启位置签到，请填写签到点经纬度')
          return
        }
        if (!this.signForm.radiusMeter || this.signForm.radiusMeter <= 0) {
          this.$message.warning('签到半径必须大于0')
          return
        }
      }
      this.signSubmitting = true
      request.post('/groupSign/create', {
        groupId: this.currentGroupId,
        title: this.signForm.title.trim(),
        endTime: this.signForm.endTime,
        locationRequired: this.signForm.locationRequired,
        locationName: this.signForm.locationName ? this.signForm.locationName.trim() : '',
        latitude: this.signForm.locationRequired === 1 ? this.signForm.latitude : null,
        longitude: this.signForm.locationRequired === 1 ? this.signForm.longitude : null,
        radiusMeter: this.signForm.locationRequired === 1 ? this.signForm.radiusMeter : null
      }).then(res => {
        if (res.code === '0') {
          this.$message.success('签到发起成功')
          this.resetSignForm()
          this.signTab = 'list'
          this.loadCurrentSignTask()
          this.loadSignTasks()
        } else {
          this.$message.error(res.msg || '发起失败')
        }
      }).finally(() => {
        this.signSubmitting = false
      })
    },
    // 学生签到
    checkInSign(taskId) {
      if (this.currentSignTask && this.currentSignTask.locationRequired === 1) {
        this.getCurrentPosition().then(position => {
          request.post('/groupSign/checkin', {
            taskId,
            latitude: position.latitude,
            longitude: position.longitude
          }).then(res => {
            if (res.code === '0') {
              this.$message.success('签到成功')
              this.loadSignResult(taskId)
              this.loadSignTasks()
            } else {
              this.$message.error(res.msg || '签到失败')
            }
          }).catch(err => {
            this.$message.error((err && err.msg) || '签到失败')
          })
        }).catch(err => {
          this.$message.warning(err || '定位失败，请检查浏览器定位权限')
        })
        return
      }

      request.post('/groupSign/checkin', { taskId }).then(res => {
        if (res.code === '0') {
          this.$message.success('签到成功')
          this.loadSignResult(taskId)
          this.loadSignTasks()
        } else {
          this.$message.error(res.msg || '签到失败')
        }
      }).catch(err => {
        this.$message.error((err && err.msg) || '签到失败')
      })
    },
    // 查看签到统计
    loadSignResult(taskId) {
      request.get(`/groupSign/result/${taskId}`).then(res => {
        if (res.code === '0') {
          this.currentSignResult = res.data
        } else {
          this.$message.error(res.msg || '加载统计失败')
        }
      }).catch(() => {
        this.currentSignResult = null
      })
    },
    // 结束签到
    endSignTask(taskId) {
      this.$confirm('确定要结束本次签到吗？结束后无法继续签到。', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        request.post(`/groupSign/end/${taskId}`).then(res => {
          if (res.code === '0') {
            this.$message.success('签到已结束')
            this.loadCurrentSignTask()
            this.loadSignTasks()
          } else {
            this.$message.error(res.msg || '结束失败')
          }
        })
      }).catch(() => {})
    },
    resetSignForm() {
      this.signForm = {
        title: '',
        endTime: null,
        locationRequired: 0,
        locationName: '',
        latitude: null,
        longitude: null,
        radiusMeter: 100
      }
    },
    // 获取浏览器当前位置（粗定位即可）
    getCurrentPosition() {
      return new Promise((resolve, reject) => {
        if (!navigator.geolocation) {
          reject('当前浏览器不支持定位')
          return
        }
        navigator.geolocation.getCurrentPosition(
          pos => {
            resolve({
              latitude: Number(pos.coords.latitude.toFixed(6)),
              longitude: Number(pos.coords.longitude.toFixed(6))
            })
          },
          () => reject('无法获取当前位置，请开启定位权限'),
          {
            enableHighAccuracy: false,
            timeout: 8000,
            maximumAge: 60000
          }
        )
      })
    },
    // 发起签到时一键获取签到点位置
    pickCurrentLocationForSign() {
      this.getCurrentPosition().then(position => {
        this.signForm.latitude = position.latitude
        this.signForm.longitude = position.longitude
        if (!this.signForm.locationName) {
          this.signForm.locationName = '课堂附近'
        }
        this.$message.success(`已获取位置：${position.latitude}, ${position.longitude}`)
      }).catch(err => {
        this.$message.warning(err || '获取位置失败')
      })
    },
    formatSignLocation(task) {
      const name = task.locationName || '课堂附近'
      const lat = task.latitude !== null && task.latitude !== undefined ? Number(task.latitude).toFixed(4) : '-'
      const lng = task.longitude !== null && task.longitude !== undefined ? Number(task.longitude).toFixed(4) : '-'
      const radius = task.radiusMeter || 100
      return `${name}（约 ${lat}, ${lng}，半径 ${radius} 米）`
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
  height: calc(50vh + 60px);
  overflow-y: scroll;
  background-color: #f8f8ff;
}

/* 群聊列表样式 */
.group-list-box {
  height: calc(50vh + 60px);
  overflow-y: auto;
  background-color: #f8f8ff;
}

.group-list-item {
  padding: 10px;
  display: flex;
  align-items: center;
  border-bottom: 1px solid #eee;
  cursor: pointer;
  transition: all 0.3s;
}

.group-list-item:hover {
  background-color: #e6f7ff;
}

.group-list-item.active {
  background-color: #bae7ff;
  border-left: 3px solid #1890ff;
}

.group-list-item:nth-last-child(1) {
  border: none;
}

.im-message-box::-webkit-scrollbar, .emoji-box::-webkit-scrollbar, .user-list-box::-webkit-scrollbar, .group-list-box::-webkit-scrollbar {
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
  padding: 10px;
  display: flex;
  align-items: center;
  border-bottom: 1px solid #eee;
  cursor: default;
  font-size: 14px;
}
.user-list-item:nth-last-child(1) {
  border: none;
}

.el-dropdown-link {
  cursor: pointer;
  font-size: 16px;
}

.el-dropdown-link:hover {
  opacity: 0.8;
}

/* 消息操作按钮 */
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
  background-color: #409EFF;
  color: white;
  padding: 6px 12px;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

.action-btn:hover {
  transform: scale(1.05);
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.5);
}

.reply-btn {
  background-color: #409EFF;
}

.reply-btn:hover {
  background-color: #66b1ff;
}

.recall-btn {
  background-color: #f56c6c;
  box-shadow: 0 2px 8px rgba(245, 108, 108, 0.3);
}

.recall-btn:hover {
  background-color: #f45454;
  box-shadow: 0 2px 12px rgba(245, 108, 108, 0.5);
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

/* @提醒功能样式 */
.mention-list {
  position: absolute;
  background: white;
  border: 1px solid #ddd;
  border-radius: 4px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  max-height: 200px;
  overflow-y: auto;
  z-index: 1000;
  min-width: 200px;
}

.mention-item {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.mention-item:hover,
.mention-item.active {
  background-color: #f5f7fa;
}

.mention-item.active {
  background-color: #ecf5ff;
}

.mention-empty {
  padding: 8px 12px;
  color: #999;
  text-align: center;
  font-size: 12px;
}

.mention-tag {
  color: #409EFF;
  background-color: #ecf5ff;
  padding: 2px 6px;
  border-radius: 3px;
  margin: 0 2px;
  font-weight: bold;
  display: inline-block;
}

/* 消息中的@标签高亮 */
.im-message .mention-tag {
  background-color: rgba(64, 158, 255, 0.2);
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

/* 投票样式 */
.vote-item {
  padding: 15px;
  margin-bottom: 10px;
  background-color: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
}

.vote-item:hover {
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.2);
}

.vote-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.vote-title {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
}

.vote-description {
  font-size: 14px;
  color: #606266;
  margin-bottom: 10px;
}

.vote-footer {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
  padding-top: 10px;
  border-top: 1px solid #f0f0f0;
}

.vote-footer span {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-right: 15px;
}
</style>
