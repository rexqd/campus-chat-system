<template>
  <div class="home-container">
    <div class="welcome-header">
      <i class="el-icon-user-solid"></i>
      欢迎您 {{user.name}}，这里是在线聊天室
    </div>

    <!-- 数据统计面板 -->
    <div class="stats-panel">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="stat-card stat-card-blue">
            <div class="stat-icon">
              <i class="el-icon-chat-dot-round"></i>
            </div>
            <div class="stat-content">
              <div class="stat-title">今日消息数</div>
              <div class="stat-value">{{ statistics.todayMessages }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card stat-card-green">
            <div class="stat-icon">
              <i class="el-icon-user"></i>
            </div>
            <div class="stat-content">
              <div class="stat-title">在线用户数</div>
              <div class="stat-value">{{ statistics.onlineUsers }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card stat-card-orange">
            <div class="stat-icon">
              <i class="el-icon-s-comment"></i>
            </div>
            <div class="stat-content">
              <div class="stat-title">总消息数</div>
              <div class="stat-value">{{ statistics.totalMessages }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card stat-card-purple">
            <div class="stat-icon">
              <i class="el-icon-s-custom"></i>
            </div>
            <div class="stat-content">
              <div class="stat-title">用户总数</div>
              <div class="stat-value">{{ statistics.totalUsers }}</div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>
    <div style="display: flex; margin-top: 30px; gap: 20px">
      <div style="flex: 1">
        <div class="section-title">
          <i class="el-icon-bell"></i> 系统公告
        </div>
        <el-collapse v-model="activeName" accordion>
          <el-collapse-item v-for="item in data" :title="item.name" :name="item.id">
            <template slot="title">
              <i class="header-icon el-icon-info"> {{item.name}} </i>
            </template>
            <div style="padding: 0 20px">{{item.content}}</div>
          </el-collapse-item>
        </el-collapse>
      </div>
      <div style="flex: 1">
        <div class="section-title">
          <i class="el-icon-data-line"></i> 快捷功能
        </div>
        <div class="quick-actions">
          <div class="action-card" @click="$router.push('/imSingle')">
            <i class="el-icon-chat-round"></i>
            <div>单人聊天</div>
          </div>
          <div class="action-card" @click="$router.push('/imGroup')">
            <i class="el-icon-chat-dot-round"></i>
            <div>群组聊天</div>
          </div>
          <div class="action-card" @click="$router.push('/person')">
            <i class="el-icon-user"></i>
            <div>个人中心</div>
          </div>
          <div class="action-card" @click="$router.push('/password')">
            <i class="el-icon-lock"></i>
            <div>修改密码</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>

import request from "@/utils/request";
import { readUser } from "@/utils/session";

export default {
  name: 'HomeView',

  data() {
    return {
      activeName: '1',
      data: [],
      user: readUser() || {},
      statistics: {
        todayMessages: 0,
        onlineUsers: 0,
        totalMessages: 0,
        totalUsers: 0
      }
    };
  },
  mounted() {
    this.findNotice();
    this.loadStatistics();
    // 每30秒更新一次统计数据
    this.timer = setInterval(() => {
      this.loadStatistics();
    }, 30000);
  },
  beforeDestroy() {
    if (this.timer) {
      clearInterval(this.timer);
    }
  },
  methods: {
    findNotice() {
      request.get("/notice").then(res => {
        if (res.code === '0') {
          this.data = res.data;
          this.activeName = res.data.length > 0 ? res.data[0].id : '';
        } else {
          this.$message.error(res.msg)
        }
      })
    },
    loadStatistics() {
      // 从后端获取完整的统计数据
      request.get("/user/statistics").then(res => {
        if (res.code === '0' && res.data) {
          this.statistics.totalUsers = res.data.totalUsers || 0;
          this.statistics.onlineUsers = res.data.onlineUsers || 0;
          this.statistics.totalMessages = res.data.totalMessages || 0;
          this.statistics.todayMessages = res.data.todayMessages || 0;
        } else {
          this.$message.error(res.msg || '获取统计数据失败');
        }
      }).catch(err => {
        console.error('获取统计数据失败:', err);
      });
    }
  }
}
</script>

<style scoped>
.home-container {
  padding: 10px;
}

.welcome-header {
  color: #2C3E50;
  font-weight: bold;
  font-size: 24px;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
  display: flex;
  align-items: center;
  gap: 10px;
}

.welcome-header i {
  font-size: 28px;
}

/* 统计面板 */
.stats-panel {
  margin-top: 30px;
}

.stat-card {
  background: white;
  border-radius: 12px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  transition: all 0.3s;
  cursor: pointer;
  height: 120px;
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.stat-icon {
  width: 70px;
  height: 70px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  color: white;
}

.stat-card-blue .stat-icon {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.stat-card-green .stat-icon {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.stat-card-orange .stat-icon {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.stat-card-purple .stat-icon {
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
}

.stat-content {
  flex: 1;
}

.stat-title {
  font-size: 14px;
  color: #999;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #333;
}

/* 区域标题 */
.section-title {
  margin-bottom: 15px;
  font-weight: bold;
  font-size: 18px;
  color: #2C3E50;
  padding-bottom: 10px;
  border-bottom: 2px solid #667eea;
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-title i {
  font-size: 20px;
  color: #667eea;
}

/* 快捷功能 */
.quick-actions {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
  margin-top: 15px;
}

.action-card {
  background: white;
  border-radius: 12px;
  padding: 30px 20px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.action-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.15);
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.action-card i {
  font-size: 36px;
  margin-bottom: 10px;
  display: block;
}

.action-card div {
  font-size: 16px;
  font-weight: 500;
}

.el-collapse-item__header {
  color: #344675 !important;
}

::v-deep .el-collapse {
  border: none;
}

::v-deep .el-collapse-item {
  background: white;
  border-radius: 8px;
  margin-bottom: 10px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

::v-deep .el-collapse-item__header {
  padding-left: 20px;
  border: none;
  background: white;
  border-radius: 8px;
}

::v-deep .el-collapse-item__wrap {
  border: none;
  background: white;
}
</style>
