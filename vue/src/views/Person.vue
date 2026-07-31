<template>
  <div style="width: 50%; margin-top: 20px">
    <el-form :model="user">
      <el-form-item label="头像" label-width="15%">
        <el-upload :action="uploadUrl" :with-credentials="true" ref="tx" :on-success="txSuccessUpload">
          <el-button size="small" type="success">点击上传</el-button>
        </el-upload>
      </el-form-item>
      <el-form-item label="姓名" label-width="15%">
        <el-input v-model="user.name" disabled autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item label="性别" label-width="15%">
        <el-radio v-model="user.sex" label="男">男</el-radio>
        <el-radio v-model="user.sex" label="女">女</el-radio>
      </el-form-item>
      <el-form-item label="年龄" label-width="15%">
        <el-input v-model="user.age" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item label="电话" label-width="15%">
        <el-input v-model="user.phone" autocomplete="off" style="width: 90%"></el-input>
      </el-form-item>
      <el-form-item label="在线状态" label-width="15%">
        <el-select v-model="user.status" placeholder="请选择状态" style="width: 90%">
          <el-option label="🟢 在线" value="ONLINE">
            <i class="status-dot" style="color: #67C23A"></i> 在线
          </el-option>
          <el-option label="🟡 忙碌" value="BUSY">
            <i class="status-dot" style="color: #E6A23C"></i> 忙碌
          </el-option>
          <el-option label="⚫ 隐身" value="INVISIBLE">
            <i class="status-dot" style="color: #909399"></i> 隐身
          </el-option>
          <el-option label="🔴 离线" value="OFFLINE">
            <i class="status-dot" style="color: #F56C6C"></i> 离线
          </el-option>
        </el-select>
      </el-form-item>
    </el-form>
    <div style="text-align: center;">
      <el-button type="primary" @click="submit()">保 存</el-button>
    </div>
  </div>
</template>

<script>
import request from "@/utils/request";
import { API_BASE_URL } from "@/utils/config";
import { readUser, writeUser } from "@/utils/session";

export default {
  data() {
    return {
      user: readUser() || {},
      uploadUrl: API_BASE_URL + '/files/upload'
    }
  },
  // 页面加载的时候，做一些事情，在created里面
  created() {
    // 初始化状态
    if (!this.user.status) {
      this.user.status = 'ONLINE'
    }
  },
  // 定义一些页面上控件出发的事件调用的方法
  methods: {
    submit() {
      request.post("/user", this.user).then(res => {
        if (res.code === '0') {
          this.$message.success("操作成功");
          // 更新localStorage中的用户信息
          writeUser(this.user)
          this.$bus.$emit('updateAvatar', this.user.avatar)
        } else {
          this.$message.error(res.msg);
        }
      })
    },
    txSuccessUpload(res) {
      if (res.code === '0') {
        this.user.avatar = `${API_BASE_URL}/files/public/${res.data}`;
      } else {
        this.$message.error(res.msg || '头像上传失败')
      }
    }
  }
}
</script>
