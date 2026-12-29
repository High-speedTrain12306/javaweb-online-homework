<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Bell, Clock, EditPen } from '@element-plus/icons-vue'
import { getStudentDashboard } from '@/api/student'
import { MY_STATUS, shortTime } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const data = ref({ todoCount: 0, upcomingCount: 0, feedbackCount: 0, todoHomeworks: [], recentGrades: [] })

onMounted(async () => {
  try { data.value = await getStudentDashboard() } catch { /* 拦截器已提示 */ } finally { loading.value = false }
})

function remainHint(hours) {
  if (hours == null) return ''
  if (hours <= 0) return '已截止'
  if (hours < 1) return '不足 1 小时'
  if (hours < 48) return `剩余 ${Number(hours).toFixed(1)} 小时`
  return `剩余 ${Math.floor(hours / 24)} 天`
}
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>学生工作台</h2>
        <p class="sub">待办作业、教师反馈与最近成绩一目了然</p>
      </div>
      <div class="actions">
        <el-button type="primary" @click="router.push('/student/homeworks')">查看我的作业</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card" style="cursor: pointer" @click="router.push('/student/homeworks')">
        <div class="stat-icon" style="background: linear-gradient(135deg,#f59e0b,#fbbf24)"><el-icon><EditPen /></el-icon></div>
        <div>
          <div class="stat-val">{{ data.todoCount }}</div>
          <div class="stat-label">待办作业（待提交或已退回）</div>
        </div>
      </div>
      <div class="stat-card" style="cursor: pointer" @click="router.push('/student/homeworks')">
        <div class="stat-icon" style="background: linear-gradient(135deg,#2f6bff,#5aa8ff)"><el-icon><Clock /></el-icon></div>
        <div>
          <div class="stat-val">{{ data.upcomingCount }}</div>
          <div class="stat-label">临近截止（72 小时内）</div>
        </div>
      </div>
      <div class="stat-card" style="cursor: pointer" @click="router.push('/student/scores')">
        <div class="stat-icon" style="background: linear-gradient(135deg,#10b981,#4ade80)"><el-icon><Bell /></el-icon></div>
        <div>
          <div class="stat-val">{{ data.feedbackCount }}</div>
          <div class="stat-label">新批改 / 退回反馈（近 7 天）</div>
        </div>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="14">
        <el-card class="panel-card" shadow="never">
          <template #header>
            <div class="card-head">
              <span>待办作业</span>
              <el-button link type="primary" @click="router.push('/student/homeworks')">全部作业 →</el-button>
            </div>
          </template>
          <el-table :data="data.todoHomeworks || []" stripe>
            <el-table-column label="作业" min-width="200">
              <template #default="{ row }">
                <div class="link" style="font-weight: 600" @click="router.push(`/student/homeworks/${row.homeworkId}`)">{{ row.title }}</div>
                <div class="muted" style="font-size: 12px">{{ row.courseName }} · {{ row.teachingClassName }}</div>
              </template>
            </el-table-column>
            <el-table-column label="截止时间" width="140">
              <template #default="{ row }">
                <div>{{ shortTime(row.deadline) }}</div>
                <div class="muted" style="font-size: 12px">{{ remainHint(row.remainHours) }}</div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="96">
              <template #default="{ row }">
                <el-tag :type="MY_STATUS[row.myStatus]?.type || 'info'" size="small" effect="plain">{{ MY_STATUS[row.myStatus]?.text || row.myStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="84" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="router.push(`/student/homeworks/${row.homeworkId}`)">
                  {{ row.myStatus === 'RETURNED' ? '重交' : '去完成' }}
                </el-button>
              </template>
            </el-table-column>
            <template #empty><el-empty description="太棒了，暂无待办作业" :image-size="70" /></template>
          </el-table>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="10">
        <el-card class="panel-card" shadow="never">
          <template #header>
            <div class="card-head">
              <span>最近成绩</span>
              <el-button link type="primary" @click="router.push('/student/scores')">全部成绩 →</el-button>
            </div>
          </template>
          <div v-if="!data.recentGrades || !data.recentGrades.length" style="padding: 24px 0">
            <el-empty description="暂无已批改的作业成绩" :image-size="70" />
          </div>
          <div v-for="g in data.recentGrades || []" :key="g.homeworkId" class="grade-row">
            <div style="flex: 1; min-width: 0">
              <div class="link" style="font-weight: 600" @click="router.push(`/student/homeworks/${g.homeworkId}`)">{{ g.title }}</div>
              <div class="muted" style="font-size: 12px">{{ g.courseName }} · {{ shortTime(g.gradedTime) }}</div>
            </div>
            <div class="score-badge" :class="{ low: g.score < g.totalScore * 0.6 }">
              <b>{{ g.score }}</b><span>/ {{ g.totalScore }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.grade-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px dashed #e2e8f0;
}
.grade-row:last-child {
  border-bottom: none;
}
.score-badge {
  display: flex;
  align-items: baseline;
  gap: 3px;
  padding: 4px 10px;
  border-radius: 8px;
  background: #ecfdf5;
  color: #059669;
}
.score-badge.low {
  background: #fef2f2;
  color: #dc2626;
}
.score-badge b {
  font-size: 20px;
}
.score-badge span {
  font-size: 12px;
  opacity: 0.8;
}
</style>