<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, EditPen, Tickets } from '@element-plus/icons-vue'
import { getStudentClass } from '@/api/student'
import { CLASS_STATUS, COURSE_TYPE, shortTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const classId = Number(route.params.id)
const loading = ref(true)
const data = ref(null)

onMounted(async () => {
  try { data.value = await getStudentClass(classId) } catch { /* 拦截器已提示 */ } finally { loading.value = false }
})
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="router.push('/student/courses')">返回我的课程</el-button>
        <h2 style="margin-top: 6px">{{ data?.teachingClassName || '课程详情' }}</h2>
        <p class="sub" v-if="data">{{ data.courseName }}（{{ data.courseCode }}）· {{ data.semester }}</p>
      </div>
      <div class="actions" v-if="data">
        <el-button :icon="Tickets" @click="router.push({ path: '/student/scores', query: { teachingClassId: classId } })">看成绩</el-button>
        <el-button type="primary" :icon="EditPen" @click="router.push({ path: '/student/homeworks', query: { teachingClassId: classId } })">看作业</el-button>
      </div>
    </div>

    <template v-if="data">
      <div class="stat-grid">
        <div class="stat-card">
          <div><div class="stat-val">{{ data.homeworkCount }}</div><div class="stat-label">课程作业总数</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val" style="color: #2f6bff">{{ data.submittedCount }}</div><div class="stat-label">我已提交次数</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val">{{ data.selectedCount }} / {{ data.capacity }}</div><div class="stat-label">已选 / 容量</div></div>
        </div>
      </div>

      <el-card class="panel-card" shadow="never">
        <template #header>课程与教学班信息</template>
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="教学班名称">{{ data.teachingClassName }}</el-descriptions-item>
          <el-descriptions-item label="教学班编号">{{ data.classCode }}</el-descriptions-item>
          <el-descriptions-item label="学期">{{ data.semester }}</el-descriptions-item>
          <el-descriptions-item label="课程名称">{{ data.courseName }}</el-descriptions-item>
          <el-descriptions-item label="课程代码">{{ data.courseCode }}</el-descriptions-item>
          <el-descriptions-item label="课程类型">
            <el-tag :type="COURSE_TYPE[data.courseType]?.type" size="small" effect="plain">{{ COURSE_TYPE[data.courseType]?.text || '—' }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="学分">{{ data.credit }} 学分</el-descriptions-item>
          <el-descriptions-item label="总学时">{{ data.totalHours }} 学时</el-descriptions-item>
          <el-descriptions-item label="开课学院">{{ data.collegeName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="授课教师">{{ data.teacherName }}<span v-if="data.teacherTitle" class="muted">（{{ data.teacherTitle }}）</span></el-descriptions-item>
          <el-descriptions-item label="教学班状态">
            <el-tag :type="CLASS_STATUS[data.status]?.type" size="small" effect="plain">{{ CLASS_STATUS[data.status]?.text || '—' }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="我的选课时间">{{ shortTime(data.selectTime) }}</el-descriptions-item>
        </el-descriptions>
      </el-card>
    </template>
  </div>
</template>