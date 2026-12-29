<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { updatePassword, updateProfile } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import { GENDER, ROLE_LABEL } from '@/utils/format'

const store = useUserStore()
const user = () => store.user || {}

const profile = reactive({ phone: user().phone || '', email: user().email || '' })
const savingProfile = ref(false)

async function saveProfile() {
  if (profile.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(profile.email)) {
    ElMessage.warning('邮箱格式不正确')
    return
  }
  savingProfile.value = true
  try {
    const u = await updateProfile({ phone: profile.phone, email: profile.email, avatar: user().avatar || null })
    store.user = u
    localStorage.setItem('user', JSON.stringify(u))
    ElMessage.success('联系方式已保存')
  } catch {
    /* 拦截器已提示 */
  } finally {
    savingProfile.value = false
  }
}

const pwdRef = ref()
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '新密码长度需为 6~20 位', trigger: 'blur' },
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_r, v, cb) => (v === pwdForm.newPassword ? cb() : cb(new Error('两次输入的密码不一致'))),
      trigger: 'blur',
    },
  ],
}
const savingPwd = ref(false)

async function savePwd() {
  if (!pwdRef.value) return
  try {
    await pwdRef.value.validate()
  } catch {
    return
  }
  savingPwd.value = true
  try {
    await updatePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，下次登录请使用新密码')
    pwdRef.value.resetFields()
  } catch {
    /* 拦截器已提示 */
  } finally {
    savingPwd.value = false
  }
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>个人中心</h2>
        <p class="sub">查看个人资料、维护联系方式与登录密码</p>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card class="panel-card" shadow="never">
          <template #header>基本资料</template>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="用户名">{{ user().username }}</el-descriptions-item>
            <el-descriptions-item label="姓名">{{ user().realName }}</el-descriptions-item>
            <el-descriptions-item label="角色">{{ ROLE_LABEL[user().role] }}</el-descriptions-item>
            <el-descriptions-item v-if="user().role !== 'ADMIN'" label="所属学院">{{ user().collegeName || '—' }}</el-descriptions-item>
            <el-descriptions-item v-if="user().role === 'STUDENT'" label="专业 / 班级">
              {{ user().majorName || '—' }} / {{ user().className || '—' }}
            </el-descriptions-item>
            <el-descriptions-item v-if="user().role === 'TEACHER'" label="职称">{{ user().title || '—' }}</el-descriptions-item>
            <el-descriptions-item label="性别">{{ GENDER[user().gender] || '未设置' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <el-card class="panel-card" shadow="never">
          <template #header>联系方式</template>
          <el-form label-width="72px">
            <el-form-item label="手机号">
              <el-input v-model="profile.phone" maxlength="20" placeholder="请输入手机号" clearable />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="profile.email" maxlength="100" placeholder="请输入邮箱" clearable />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存联系方式</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12">
        <el-card class="panel-card" shadow="never">
          <template #header>修改密码</template>
          <el-form ref="pwdRef" :model="pwdForm" :rules="pwdRules" label-width="92px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6~20 位新密码" />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirm">
              <el-input v-model="pwdForm.confirm" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingPwd" @click="savePwd">修改密码</el-button>
            </el-form-item>
          </el-form>
          <p class="form-tip">修改密码后当前 token 仍有效，下次登录请使用新密码。</p>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
@media (max-width: 991px) {
  .el-col + .el-col {
    margin-top: 0;
  }
}
</style>