<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, School, Tickets, User } from '@element-plus/icons-vue'
import { getTeacherDashboard } from '@/api/teacher'
import { remainText, shortTime } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const data = ref({ classCount: 0, studentCount: 0, pendingGradeCount: 0, upcomingHomeworks: [] })

onMounted(async () => {
  try {
    data.value = await getTeacherDashboard()
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
})
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>教师工作台</h2>
        <p class="sub">查看任教概况与临近截止的作业</p>
      </div>
      <div class="actions">
        <el-button type="primary" @click="router.push('/teacher/homeworks')">进入作业管理</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon" style="background: linear-gradient(135deg,#2f6bff,#5aa8ff)"><el-icon><School /></el-icon></div>
        <div>
          <div class="stat-val">{{ data.classCount }}</div>
          <div class="stat-label">任教教学班</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: linear-gradient(135deg,#10b981,#4ade80)"><el-icon><User /></el-icon></div>
        <div>
          <div class="stat-val">{{ data.studentCount }}</div>
          <div class="stat-label">任教学生（去重）</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: linear-gradient(135deg,#f59e0b,#fbbf24)"><el-icon><Tickets /></el-icon></div>
        <div>
          <div class="stat-val">{{ data.pendingGradeCount }}</div>
          <div class="stat-label">待批改提交</div>
        </div>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <template #header>
        <div class="card-head">
          <span><el-icon style="vertical-align: -2px"><Clock /></el-icon> 临近截止的作业</span>
          <el-button link type="primary" @click="router.push('/teacher/homeworks')">全部作业 →</el-button>
        </div>
      </template>
      <el-table :data="data.upcomingHomeworks || []" stripe>
        <el-table-column prop="title" label="作业标题" min-width="220" />
        <el-table-column prop="teachingClassName" label="教学班" min-width="180" />
        <el-table-column prop="courseName" label="课程" width="120" />
        <el-table-column label="截止时间" width="170">
          <template #default="{ row }">
            <div>{{ shortTime(row.deadline) }}</div>
            <el-tag size="small" type="warning" effect="plain">{{ remainText(row.deadline) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="已交 / 应交" width="110">
          <template #default="{ row }">{{ row.submittedCount }} / {{ row.totalCount }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/teacher/homeworks/${row.id}/submissions`)">查看提交</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无临近截止的已发布作业" :image-size="80" />
        </template>
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>