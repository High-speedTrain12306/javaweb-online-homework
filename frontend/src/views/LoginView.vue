<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const demoAccounts = [
  { label: '管理员', username: 'admin', type: 'danger' },
  { label: '教师', username: 'JXUST001', type: 'warning' },
  { label: '学生', username: '11408001', type: 'success' },
]

function fill(acc) {
  form.username = acc.username
  form.password = '123456'
}

async function onSubmit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    const user = await store.login({ username: form.username.trim(), password: form.password })
    ElMessage.success(`欢迎回来，${user.realName || user.username}`)
    const prefix = '/' + String(user.role).toLowerCase()
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    router.replace(redirect.startsWith(prefix) ? redirect : store.home)
  } catch {
    /* 错误提示已由 axios 拦截器弹出 */
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="intro">
      <div class="intro-brand">
        <div class="logo">CS</div>
        <span>计算机学科在线作业系统</span>
      </div>
      <div class="intro-main">
        <h1>让每一次作业<br />都有迹可循</h1>
        <p>面向高校教学场景的前后端分离在线作业平台：管理员维护院系与教学班，教师布置作业、批改评分、统计提交情况，学生在线提交附件并查看成绩反馈。</p>
        <ul class="feature-list">
          <li><span class="dot"></span>学院 → 专业 → 行政班 → 教学班四级教学组织</li>
          <li><span class="dot"></span>作业草稿 / 发布、迟交判定、退回重做完整闭环</li>
          <li><span class="dot"></span>提交率、平均分、分数段分布可视化统计</li>
          <li><span class="dot"></span>PC / 平板 / 手机响应式适配</li>
        </ul>
      </div>
      <p class="intro-foot">JavaWeb 课程设计 · Spring Boot 4 + Vue 3</p>
    </section>

    <section class="form-side">
      <el-card class="login-card" shadow="never">
        <h2>欢迎登录</h2>
        <p class="sub">请使用学号 / 工号 / 账号登录，初始密码为 123456</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="onSubmit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="例如 admin、JXUST001、11408001" :prefix-icon="User" clearable autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" :prefix-icon="Lock" show-password autocomplete="current-password" @keyup.enter="onSubmit" />
          </el-form-item>
          <el-button type="primary" class="submit-btn" :loading="loading" @click="onSubmit">登 录</el-button>
        </el-form>

        <div class="demo-box">
          <span class="muted">快速填充体验账号：</span>
          <div class="demo-tags">
            <el-tag v-for="a in demoAccounts" :key="a.username" :type="a.type" effect="plain" class="demo-tag" @click="fill(a)">
              {{ a.label }} {{ a.username }}
            </el-tag>
          </div>
        </div>
      </el-card>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  background: #f3f6fb;
}

.intro {
  flex: 1.05;
  background:
    radial-gradient(circle at 15% 20%, rgba(90, 168, 255, 0.35), transparent 45%),
    radial-gradient(circle at 85% 80%, rgba(103, 194, 58, 0.25), transparent 40%),
    linear-gradient(150deg, #14223c 0%, #1c3a6e 55%, #2456a8 100%);
  color: #fff;
  padding: 44px 56px;
  display: flex;
  flex-direction: column;
}

.intro-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.logo {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #4f8cff, #85bcff);
}

.intro-main {
  margin: auto 0;
  max-width: 520px;
}

.intro-main h1 {
  font-size: 42px;
  line-height: 1.3;
  font-weight: 700;
  letter-spacing: 1px;
}

.intro-main p {
  margin-top: 18px;
  font-size: 15px;
  line-height: 1.9;
  color: #c9d8f2;
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 26px 0 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  font-size: 14px;
  color: #dbe7fa;
}

.feature-list li {
  display: flex;
  align-items: center;
  gap: 10px;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #6fb1ff;
  flex-shrink: 0;
}

.intro-foot {
  font-size: 12px;
  color: #8fa9d2;
}

.form-side {
  flex: 0.95;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 20px;
}

.login-card {
  width: 100%;
  max-width: 420px;
  border-radius: 14px;
  border: 1px solid #e4ebf5;
  padding: 10px 8px;
}

.login-card :deep(.el-card__body) {
  padding: 22px 18px 20px;
}

.login-card h2 {
  font-size: 24px;
  font-weight: 700;
}

.login-card .sub {
  margin: 8px 0 20px;
  font-size: 13px;
  color: #7a8799;
}

.submit-btn {
  width: 100%;
  margin-top: 6px;
  letter-spacing: 4px;
}

.demo-box {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px dashed #e1e8f2;
}

.demo-tags {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.demo-tag {
  cursor: pointer;
}

@media (max-width: 900px) {
  .intro {
    display: none;
  }

  .login-page {
    background:
      radial-gradient(circle at 12% 8%, rgba(64, 158, 255, 0.18), transparent 42%),
      #f3f6fb;
  }
}
</style>