import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const MainLayout = () => import('@/layout/MainLayout.vue')

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/',
    component: MainLayout,
    redirect: '/login',
    children: [
      // ========== 个人中心（三端共用） ==========
      { path: 'profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人中心' } },

      // ========== 管理员端 ==========
      { path: 'admin/dashboard', name: 'admin-dashboard', component: () => import('@/views/admin/AdminDashboard.vue'), meta: { roles: ['ADMIN'], title: '工作台' } },
      { path: 'admin/colleges', name: 'admin-colleges', component: () => import('@/views/admin/CollegeList.vue'), meta: { roles: ['ADMIN'], title: '学院管理' } },
      { path: 'admin/majors', name: 'admin-majors', component: () => import('@/views/admin/MajorList.vue'), meta: { roles: ['ADMIN'], title: '专业管理' } },
      { path: 'admin/classes', name: 'admin-classes', component: () => import('@/views/admin/ClassList.vue'), meta: { roles: ['ADMIN'], title: '行政班管理' } },
      { path: 'admin/users', name: 'admin-users', component: () => import('@/views/admin/UserList.vue'), meta: { roles: ['ADMIN'], title: '用户管理' } },
      { path: 'admin/courses', name: 'admin-courses', component: () => import('@/views/admin/CourseList.vue'), meta: { roles: ['ADMIN'], title: '课程管理' } },
      { path: 'admin/teaching-classes', name: 'admin-teaching-classes', component: () => import('@/views/admin/TeachingClassList.vue'), meta: { roles: ['ADMIN'], title: '教学班管理' } },
      { path: 'admin/teaching-classes/:id', name: 'admin-teaching-class-detail', component: () => import('@/views/admin/TeachingClassDetail.vue'), meta: { roles: ['ADMIN'], title: '教学班详情' } },

      // ========== 教师端 ==========
      { path: 'teacher/dashboard', name: 'teacher-dashboard', component: () => import('@/views/teacher/TeacherDashboard.vue'), meta: { roles: ['TEACHER'], title: '工作台' } },
      { path: 'teacher/classes', name: 'teacher-classes', component: () => import('@/views/teacher/TeacherClasses.vue'), meta: { roles: ['TEACHER'], title: '我的教学班' } },
      { path: 'teacher/classes/:id', name: 'teacher-class-detail', component: () => import('@/views/teacher/TeacherClassDetail.vue'), meta: { roles: ['TEACHER'], title: '教学班详情' } },
      { path: 'teacher/homeworks', name: 'teacher-homeworks', component: () => import('@/views/teacher/TeacherHomeworks.vue'), meta: { roles: ['TEACHER'], title: '作业管理' } },
      { path: 'teacher/homeworks/:id/submissions', name: 'teacher-submissions', component: () => import('@/views/teacher/TeacherSubmissions.vue'), meta: { roles: ['TEACHER'], title: '批改列表' } },
      { path: 'teacher/homeworks/:id/statistics', name: 'teacher-statistics', component: () => import('@/views/teacher/TeacherStatistics.vue'), meta: { roles: ['TEACHER'], title: '作业统计' } },
      { path: 'teacher/submissions/:id', name: 'teacher-submission-detail', component: () => import('@/views/teacher/SubmissionDetail.vue'), meta: { roles: ['TEACHER'], title: '批改详情' } },

      // ========== 学生端 ==========
      { path: 'student/dashboard', name: 'student-dashboard', component: () => import('@/views/student/StudentDashboard.vue'), meta: { roles: ['STUDENT'], title: '首页' } },
      { path: 'student/courses', name: 'student-courses', component: () => import('@/views/student/StudentCourses.vue'), meta: { roles: ['STUDENT'], title: '我的课程' } },
      { path: 'student/courses/:id', name: 'student-course-detail', component: () => import('@/views/student/StudentCourseDetail.vue'), meta: { roles: ['STUDENT'], title: '课程详情' } },
      { path: 'student/homeworks', name: 'student-homeworks', component: () => import('@/views/student/StudentHomeworks.vue'), meta: { roles: ['STUDENT'], title: '我的作业' } },
      { path: 'student/homeworks/:id', name: 'student-homework-detail', component: () => import('@/views/student/StudentHomeworkDetail.vue'), meta: { roles: ['STUDENT'], title: '作业详情' } },
      { path: 'student/scores', name: 'student-scores', component: () => import('@/views/student/StudentScores.vue'), meta: { roles: ['STUDENT'], title: '我的成绩' } },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { public: true, title: '页面不存在' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async (to) => {
  document.title = to.meta.title ? `${to.meta.title} - 计算机学科在线作业系统` : '计算机学科在线作业系统'
  const store = useUserStore()

  if (to.meta.public) {
    // 已登录时访问登录页 → 直接回各自工作台
    if (to.path === '/login' && store.token) {
      if (!store.user) {
        try {
          await store.fetchMe()
        } catch {
          store.clear()
          return true
        }
      }
      return store.home
    }
    return true
  }

  if (!store.token) {
    return { path: '/login', query: to.fullPath !== '/' ? { redirect: to.fullPath } : {} }
  }
  if (!store.user) {
    try {
      await store.fetchMe()
    } catch {
      store.clear()
      return { path: '/login' }
    }
  }
  if (to.meta.roles && !to.meta.roles.includes(store.user.role)) {
    return store.home
  }
  return true
})

export default router