<template>
  <div>
    <div class="toolbar">
      <el-upload
        :action="uploadUrl"
        :data="{ groupId }"
        :with-credentials="true"
        :on-success="handleSuccess"
        :on-error="handleError"
        :show-file-list="false"
        :before-upload="beforeUpload">
        <el-button size="small" type="primary" icon="el-icon-upload">上传文件</el-button>
      </el-upload>
    </div>

    <div v-if="files.length === 0" class="empty-state">
      <i class="el-icon-folder-opened empty-icon"></i>
      <div>暂无文件</div>
    </div>

    <div v-else class="table-wrap">
      <el-table :data="files" max-height="400">
        <el-table-column prop="fileName" label="文件名" min-width="180">
          <template slot-scope="scope">
            <i :class="fileIcon(scope.row.fileType)" class="file-icon"></i>{{ scope.row.fileName }}
          </template>
        </el-table-column>
        <el-table-column label="大小" width="90">
          <template slot-scope="scope">{{ formatSize(scope.row.fileSize) }}</template>
        </el-table-column>
        <el-table-column prop="uploaderName" label="上传者" width="90" />
        <el-table-column label="上传时间" width="140">
          <template slot-scope="scope">{{ scope.row.uploadTime ? scope.row.uploadTime.substring(0, 16) : '' }}</template>
        </el-table-column>
        <el-table-column prop="downloadCount" label="下载" width="70" />
        <el-table-column label="操作" width="140" fixed="right">
          <template slot-scope="scope">
            <el-button type="text" icon="el-icon-download" @click="download(scope.row)">下载</el-button>
            <el-button
              v-if="canManage || scope.row.uploaderId === user.id"
              type="text"
              icon="el-icon-delete"
              class="delete-button"
              @click="remove(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script>
import request from '@/utils/request'
import { API_BASE_URL } from '@/utils/config'
import { downloadBlob } from '@/utils/chat'

export default {
  name: 'GroupFilesPanel',
  props: {
    groupId: { type: Number, required: true },
    user: { type: Object, required: true },
    canManage: { type: Boolean, default: false }
  },
  data() {
    return {
      files: [],
      uploadUrl: API_BASE_URL + '/groupFile/upload'
    }
  },
  watch: {
    groupId: {
      immediate: true,
      handler() { this.loadFiles() }
    }
  },
  methods: {
    loadFiles() {
      if (!this.groupId) return
      request.get(`/groupFile/list/${this.groupId}`).then(res => {
        this.files = res.code === '0' ? (res.data || []) : []
      }).catch(() => { this.files = [] })
    },
    beforeUpload(file) {
      if (file.size > 20 * 1024 * 1024) {
        this.$message.error('文件大小不能超过20MB')
        return false
      }
      return true
    },
    handleSuccess(res) {
      if (res.code !== '0') {
        this.$message.error(res.msg || '上传失败')
        return
      }
      this.$message.success('文件上传成功')
      this.loadFiles()
      this.$emit('uploaded', res.data)
    },
    handleError() {
      this.$message.error('文件上传失败')
    },
    download(file) {
      request.get(`/groupFile/download/${file.id}`, { responseType: 'blob' }).then(blob => {
        downloadBlob(blob, file.fileName)
        this.loadFiles()
      })
    },
    remove(file) {
      this.$confirm('确定要删除这个文件吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => request.delete(`/groupFile/${file.id}`)).then(res => {
        if (res.code !== '0') {
          this.$message.error(res.msg)
          return
        }
        this.$message.success('删除成功')
        this.loadFiles()
        this.$emit('deleted', file)
      }).catch(() => {})
    },
    formatSize(bytes) {
      if (!bytes) return '0 B'
      const sizes = ['B', 'KB', 'MB', 'GB']
      const index = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), sizes.length - 1)
      return `${(bytes / Math.pow(1024, index)).toFixed(2)} ${sizes[index]}`
    },
    fileIcon(fileType) {
      const type = (fileType || '').toLowerCase()
      if (['.jpg', '.jpeg', '.png', '.gif', '.webp'].includes(type)) return 'el-icon-picture'
      if (['.xls', '.xlsx'].includes(type)) return 'el-icon-s-grid'
      if (['.zip'].includes(type)) return 'el-icon-folder-opened'
      return 'el-icon-document'
    }
  }
}
</script>

<style scoped>
.toolbar { margin-bottom: 15px; }
.empty-state { padding: 40px; color: #999; text-align: center; }
.empty-icon { display: block; margin-bottom: 10px; font-size: 48px; }
.table-wrap { overflow-x: auto; }
.file-icon { margin-right: 5px; }
.delete-button { color: #f56c6c; }
</style>
