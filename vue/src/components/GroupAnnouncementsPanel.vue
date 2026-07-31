<template>
  <el-dialog title="群公告" :visible.sync="visible" width="700px" @closed="resetForm">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="公告列表" name="list">
        <div v-if="announcements.length === 0" class="empty-state">
          <i class="el-icon-bell"></i>
          <div>暂无公告</div>
        </div>
        <div v-else class="announcement-list">
          <div v-for="item in announcements" :key="item.id" class="announcement-item">
            <div class="announcement-header">
              <div class="title-row">
                <el-tag v-if="item.isTop === 1" type="danger" size="mini">置顶</el-tag>
                <span class="announcement-title">{{ item.title }}</span>
              </div>
              <div v-if="item.creatorId === user.id" class="actions">
                <el-button size="mini" type="text" icon="el-icon-edit" @click="edit(item)">编辑</el-button>
                <el-button v-if="item.isTop === 0" size="mini" type="text" icon="el-icon-top" @click="toggleTop(item)">置顶</el-button>
                <el-button v-else size="mini" type="text" icon="el-icon-bottom" @click="toggleTop(item)">取消置顶</el-button>
                <el-button class="delete-button" size="mini" type="text" icon="el-icon-delete" @click="remove(item.id)">删除</el-button>
              </div>
            </div>
            <div class="announcement-content">{{ item.content }}</div>
            <div class="announcement-footer">
              <span><i class="el-icon-user"></i>{{ item.creatorName }}</span>
              <span><i class="el-icon-time"></i>{{ item.createTime }}</span>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane v-if="canManage" label="发布公告" name="create">
        <el-form :model="form" label-width="80px">
          <el-form-item label="公告标题">
            <el-input v-model="form.title" placeholder="请输入公告标题" maxlength="100" show-word-limit />
          </el-form-item>
          <el-form-item label="公告内容">
            <el-input v-model="form.content" type="textarea" placeholder="请输入公告内容" :rows="6" maxlength="500" show-word-limit />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="submit">
              <i class="el-icon-check"></i> {{ form.id ? '保存修改' : '发布公告' }}
            </el-button>
            <el-button @click="cancelEdit"><i class="el-icon-close"></i> 取消</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script>
import request from '@/utils/request'

const emptyForm = () => ({ id: null, title: '', content: '', groupId: null })

export default {
  name: 'GroupAnnouncementsPanel',
  props: {
    groupId: { type: Number, required: true },
    user: { type: Object, required: true },
    canManage: { type: Boolean, default: false }
  },
  data() {
    return {
      visible: false,
      activeTab: 'list',
      announcements: [],
      form: emptyForm(),
      submitting: false
    }
  },
  watch: {
    groupId() {
      if (this.visible) this.load()
    }
  },
  methods: {
    open() {
      this.visible = true
      this.activeTab = 'list'
      this.resetForm()
      this.load()
    },
    load() {
      request.get(`/groupAnnouncement/list/${this.groupId}`).then(res => {
        if (res.code === '0') this.announcements = res.data || []
        else this.$message.error(res.msg || '加载公告失败')
      }).catch(() => {
        this.announcements = []
        this.$message.error('加载公告失败')
      })
    },
    edit(item) {
      this.form = { id: item.id, title: item.title, content: item.content, groupId: this.groupId }
      this.activeTab = 'create'
    },
    submit() {
      const title = this.form.title && this.form.title.trim()
      const content = this.form.content && this.form.content.trim()
      if (!title) return this.$message.warning('请输入公告标题')
      if (!content) return this.$message.warning('请输入公告内容')

      this.submitting = true
      const payload = { ...this.form, title, content, groupId: this.groupId }
      const url = payload.id ? '/groupAnnouncement/update' : '/groupAnnouncement/create'
      const method = payload.id ? 'put' : 'post'
      request[method](url, payload).then(res => {
        if (res.code !== '0') return this.$message.error(res.msg || '发布失败')
        this.$message.success(payload.id ? '修改成功' : '发布成功')
        this.cancelEdit()
        this.load()
      }).finally(() => {
        this.submitting = false
      })
    },
    cancelEdit() {
      this.resetForm()
      this.activeTab = 'list'
    },
    resetForm() {
      this.form = emptyForm()
    },
    remove(id) {
      this.$confirm('确定要删除这条公告吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => request.delete(`/groupAnnouncement/${id}`)).then(res => {
        if (res.code !== '0') return this.$message.error(res.msg || '删除失败')
        this.$message.success('删除成功')
        this.load()
      }).catch(() => {})
    },
    toggleTop(item) {
      const isTop = item.isTop === 1 ? 0 : 1
      request.put(`/groupAnnouncement/toggleTop/${item.id}`, null, { params: { isTop } }).then(res => {
        if (res.code !== '0') return this.$message.error(res.msg || '操作失败')
        this.$message.success(isTop === 1 ? '已置顶' : '已取消置顶')
        this.load()
      })
    }
  }
}
</script>

<style scoped>
.empty-state { text-align: center; padding: 40px; color: #999; }
.empty-state i { display: block; margin-bottom: 10px; font-size: 48px; }
.announcement-list { max-height: 400px; overflow-y: auto; }
.announcement-item { margin-bottom: 15px; padding: 15px; border: 1px solid #ebeef5; border-radius: 4px; background: white; transition: box-shadow .3s; }
.announcement-item:hover { box-shadow: 0 2px 12px rgba(0, 0, 0, .1); }
.announcement-header, .title-row, .actions, .announcement-footer span { display: flex; align-items: center; }
.announcement-header { justify-content: space-between; margin-bottom: 10px; }
.title-row { gap: 10px; }
.actions { gap: 5px; }
.announcement-title { color: #303133; font-size: 16px; font-weight: bold; }
.announcement-content { margin-bottom: 10px; color: #606266; font-size: 14px; line-height: 1.6; white-space: pre-wrap; }
.announcement-footer { display: flex; justify-content: space-between; padding-top: 10px; border-top: 1px solid #f0f0f0; color: #909399; font-size: 12px; }
.announcement-footer span { gap: 5px; }
.delete-button { color: #f56c6c; }
</style>
