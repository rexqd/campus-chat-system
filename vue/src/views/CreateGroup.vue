<template>
  <div class="create-group-container">
    <el-card class="create-group-card">
      <div slot="header" class="card-header">
        <span><i class="el-icon-plus"></i> 创建新群聊</span>
      </div>
      
      <el-form :model="groupForm" :rules="rules" ref="groupForm" label-width="100px">
        <el-form-item label="群聊名称" prop="groupName">
          <el-input v-model="groupForm.groupName" placeholder="请输入群聊名称"></el-input>
        </el-form-item>
        
        <el-form-item label="群聊头像" prop="groupAvatar">
          <el-input v-model="groupForm.groupAvatar" placeholder="群聊头像URL（可选）">
            <el-button slot="append" @click="useDefaultAvatar">使用默认</el-button>
          </el-input>
        </el-form-item>
        
        <el-form-item label="群聊描述">
          <el-input type="textarea" v-model="groupForm.description" placeholder="请输入群聊描述（可选）"></el-input>
        </el-form-item>
        
        <el-form-item label="选择成员">
          <el-transfer
            v-model="selectedMembers"
            filterable
            :titles="['可选成员', '已选成员']"
            :button-texts="['移除', '添加']"
            :format="{
              noChecked: '${total}',
              hasChecked: '${checked}/${total}'
            }"
            :data="allStudents"
            :props="{
              key: 'id',
              label: 'name'
            }">
          </el-transfer>
        </el-form-item>
      </el-form>
      
      <div style="text-align: center; margin-top: 20px;">
        <el-button @click="cancel">取消</el-button>
        <el-button type="primary" @click="createGroup" :loading="loading">创建群聊</el-button>
      </div>
    </el-card>
  </div>
</template>

<script>
import request from "@/utils/request";
import defaultGroupAvatar from "@/assets/avatars/group.svg";

export default {
  name: "CreateGroup",
  data() {
    return {
      groupForm: {
        groupName: '',
        groupAvatar: defaultGroupAvatar,
        description: ''
      },
      rules: {
        groupName: [
          { required: true, message: '请输入群聊名称', trigger: 'blur' },
          { min: 2, max: 30, message: '长度在 2 到 30 个字符', trigger: 'blur' }
        ]
      },
      allStudents: [],
      selectedMembers: [],
      loading: false
    }
  },
  mounted() {
    this.loadStudents();
  },
  methods: {
    loadStudents() {
      request.get('/user').then(res => {
        if (res.code === '0') {
          // 显示学生和老师角色的用户（不区分大小写）
          this.allStudents = res.data
            .filter(user => {
              const role = user.role ? user.role.toLowerCase() : '';
              return role === 'student' || role === 'teacher';
            })
            .map(user => ({
              id: user.id,
              name: user.name + (user.role && user.role.toLowerCase() === 'teacher' ? ' (老师)' : ''),
              role: user.role
            }));
        }
      });
    },
    useDefaultAvatar() {
      this.groupForm.groupAvatar = defaultGroupAvatar;
    },
    createGroup() {
      this.$refs.groupForm.validate(valid => {
        if (valid) {
          this.loading = true;
          
          // 准备成员数据
          const members = this.allStudents.filter(s => this.selectedMembers.includes(s.id));
          const memberIds = members.map(m => m.id);
          const memberNames = members.map(m => m.name);
          const memberRoles = members.map(m => m.role);
          
          const params = {
            groupName: this.groupForm.groupName,
            groupAvatar: this.groupForm.groupAvatar,
            description: this.groupForm.description,
            memberIds: memberIds,
            memberNames: memberNames,
            memberRoles: memberRoles
          };
          
          request.post('/chatGroup/create', params).then(res => {
            this.loading = false;
            if (res.code === '0') {
              this.$message.success('群聊创建成功！');
              this.$router.push('/imGroup');
            } else {
              this.$message.error(res.msg);
            }
          }).catch(() => {
            this.loading = false;
          });
        }
      });
    },
    cancel() {
      this.$router.back();
    }
  }
}
</script>

<style scoped>
.create-group-container {
  padding: 20px;
  display: flex;
  justify-content: center;
}

.create-group-card {
  width: 700px;
}

.card-header {
  font-size: 18px;
  font-weight: bold;
  color: #409EFF;
}
</style>
