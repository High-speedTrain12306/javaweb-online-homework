<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown, Collection, Expand, Fold, HomeFilled, Notebook, Odometer, OfficeBuilding,
  Reading, School, Tickets, TrendCharts, User,
} from '@element-plus/icons-vue'
import { ROLE_LABEL, ROLE_TAG } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const width = ref(window.innerWidth)
const drawer = ref(false)
const isMobile = computed(() => width.value < 768)
const isTablet = computed(() => width.value < 1200)
const onResize = () => { width.value = window.innerWidth }
onMounted(() => window.addEventListener('resize', onResize))
onBeforeUnmount(() => window.removeEventListener('resize', onResize))

const MENUS = {
  ADMIN: [
    { path: '/admin/dashboard', title: '工作台', icon: Odometer },
    { path: '/admin/colleges', title: '学院管理', icon: OfficeBuilding },
    { path: '/admin/majors', title: '专业管理', icon: Collection },
    { path: '/admin/classes', title: '行政班管理', icon: School },
    { path: '/admin/users', title: '用户管理', icon: User },
    { path: '/admin/courses', title: '课程管理', icon: Reading },
    { path: '/admin/teaching-classes', title: '教学班管理', icon: Notebook },
  ],
  TEACHER: [
    { path: '/teacher/dashboard', title: '工作台', icon: Odometer },
    { path: '/teacher/classes', title: '我的教学班', icon: School },
    { path: '/teacher/homeworks', title: '作业管理', icon: Tickets },
  ],
  STUDENT: [
    { path: '/student/dashboard', title: '首页', icon: HomeFilled },
    { path: '/student/courses', title: '我的课程', icon: Reading },
    { path: '/student/homeworks', title: '我的作业', icon: Tickets },
    { path: '/student/scores', title: '我的成绩', icon: TrendCharts },
  ],
}

const menus = computed(() => MENUS[store.role] || [])

// 子页面高亮对应的一级菜单
const activeMenu = computed(() => {
  const p = route.path
  if (p.startsWith('/admin/teaching-classes')) return '/admin/teaching-classes'
  if (p.startsWith('/teacher/classes') || p.startsWith('/teacher/submissions')) return p.startsWith('/teacher/submissions') ? '/teacher/homeworks' : '/teacher/classes'
  if (p.startsWith('/teacher/homeworks')) return '/teacher/homeworks'
  if (p.startsWith('/student/courses')) return '/student/courses'
  if (p.startsWith('/student/homeworks')) return '/student/homeworks'
  return p
})

const initial = computed(() => (store.user?.realName || store.user?.username || '?').slice(0, 1))

function go(path) {
  drawer.value = false
  router.push(path)
}

async function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/profile')
    return
  }
  if (cmd === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning', confirmButtonText: '退出', cancelButtonText: '取消' })
    } catch {
      return
    }
    await store.logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}
</script>

<template>
  <div class="layout">
    <!-- 桌面 / 平板侧边栏 -->
    <aside v-if="!isMobile" class="sidebar" :class="{ collapsed: isTablet }">
      <div class="brand">
        <div class="logo">CS</div>
        <div v-if="!isTablet" class="brand-text">
          <strong>在线作业系统</strong>
          <span>计算机学科</span>
        </div>
      </div>
      <el-menu :default-active="activeMenu" :collapse="isTablet" :collapse-transition="false" router class="side-menu">
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
          <el-icon><component :is="m.icon" /></el-icon>
          <template #title>{{ m.title }}</template>
        </el-menu-item>
      </el-menu>
    </aside>

    <!-- 手机端抽屉菜单 -->
    <el-drawer v-model="drawer" direction="ltr" size="236px" :with-header="false">
      <div class="drawer-head">
        <div class="logo">CS</div>
        <div class="brand-text">
          <strong>在线作业系统</strong>
          <span>{{ ROLE_LABEL[store.role] }}端</span>
        </div>
      </div>
      <el-menu :default-active="activeMenu" class="side-menu drawer-menu">
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path" @click="go(m.path)">
          <el-icon><component :is="m.icon" /></el-icon>
          <template #title>{{ m.title }}</template>
        </el-menu-item>
        <el-menu-item index="/profile" @click="go('/profile')">
          <el-icon><User /></el-icon>
          <template #title>个人中心</template>
        </el-menu-item>
      </el-menu>
    </el-drawer>

    <div class="main">
      <header class="topbar">
        <div class="top-left">
          <el-button v-if="isMobile" text :icon="Expand" circle aria-label="打开菜单" @click="drawer = true" />
          <span class="top-title">{{ route.meta.title || '' }}</span>
        </div>
        <div class="top-right">
          <el-tag :type="ROLE_TAG[store.role]" effect="plain" size="small" class="hide-sm">{{ ROLE_LABEL[store.role] }}</el-tag>
          <el-dropdown trigger="click" @command="onCommand">
            <span class="user-chip">
              <span class="avatar">{{ initial }}</span>
              <span class="uname hide-sm">{{ store.user?.realName || store.user?.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  <span class="muted">{{ store.user?.username }} · {{ ROLE_LABEL[store.role] }}</span>
                </el-dropdown-item>
                <el-dropdown-item divided command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content-wrap" :class="{ 'has-bottom-nav': isMobile && store.role === 'STUDENT' }">
        <router-view />
      </main>
    </div>

    <!-- 学生端手机底部导航 -->
    <nav v-if="isMobile && store.role === 'STUDENT'" class="bottom-nav">
      <router-link v-for="m in menus" :key="m.path" :to="m.path" class="bn-item" :class="{ active: activeMenu === m.path }">
        <el-icon :size="20"><component :is="m.icon" /></el-icon>
        <span>{{ m.title }}</span>
      </router-link>
      <router-link to="/profile" class="bn-item" :class="{ active: route.path === '/profile' }">
        <el-icon :size="20"><User /></el-icon>
        <span>我的</span>
      </router-link>
    </nav>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  min-height: 100%;
  background: #f3f6fb;
}

.sidebar {
  width: 220px;
  flex-shrink: 0;
  background: #16233b;
  color: #d8e2f3;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  transition: width 0.18s ease;
}

.sidebar.collapsed {
  width: 64px;
}

.brand,
.drawer-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 16px;
}

.logo {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-weight: 700;
  font-size: 15px;
  color: #fff;
  background: linear-gradient(135deg, #2f6bff, #5aa8ff);
  flex-shrink: 0;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
  white-space: nowrap;
}

.brand-text strong {
  font-size: 15px;
  color: #fff;
}

.brand-text span {
  font-size: 12px;
  color: #8fa4c4;
}

.side-menu {
  border-right: none;
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: #b9c8df;
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.08);
  --el-menu-active-color: #ffffff;
  flex: 1;
}

.side-menu :deep(.el-menu-item) {
  margin: 4px 10px;
  height: 46px;
  border-radius: 8px;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2f6bff, #4f8cff);
  color: #fff;
  font-weight: 600;
}

.sidebar.collapsed .side-menu :deep(.el-menu-item) {
  margin: 4px 8px;
  padding: 0 !important;
  justify-content: center;
}

.drawer-menu {
  --el-menu-bg-color: #fff;
  --el-menu-text-color: #33415a;
  --el-menu-hover-bg-color: #f2f6ff;
  --el-menu-active-color: #2f6bff;
}

.drawer-menu :deep(.el-menu-item.is-active) {
  background: #eaf2ff;
  color: #2f6bff;
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  height: 58px;
  background: #fff;
  border-bottom: 1px solid #e6ecf5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  position: sticky;
  top: 0;
  z-index: 100;
}

.top-left {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.top-title {
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 6px;
  border-radius: 8px;
  outline: none;
}

.user-chip:hover {
  background: #f3f6fb;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #2f6bff, #6aa6ff);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
}

.uname {
  font-size: 14px;
  color: #2b3a52;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.content-wrap {
  flex: 1;
  padding: 20px;
  min-width: 0;
}

.content-wrap.has-bottom-nav {
  padding-bottom: 76px;
}

.bottom-nav {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  height: 58px;
  background: #fff;
  border-top: 1px solid #e6ecf5;
  display: flex;
  z-index: 200;
  padding-bottom: env(safe-area-inset-bottom);
}

.bn-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  font-size: 11px;
  color: #7a8799;
}

.bn-item.active {
  color: #2f6bff;
  font-weight: 600;
}

@media (max-width: 767px) {
  .topbar {
    padding: 0 12px;
  }

  .content-wrap {
    padding: 14px 12px;
  }
}
</style>