<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElEmpty } from 'element-plus'
import { pageStudentClasses } from '@/api/student'
import { COURSE_TYPE, shortDate } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 9 })

async function load() {
  loading.value = true
  try {
    const data = await pageStudentClasses(query)
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>我的课程</h2>
        <p class="sub">显示已选教学班，可进入查看课程详情与作业</p>
      </div>
    </div>

    <div v-loading="loading">
      <el-empty v-if="!loading && !list.length" description="暂未选课，请联系管理员或教师添加选课" :image-size="90" />

      <div class="course-grid" v-else>
        <div v-for="c in list" :key="c.id" class="course-card">
          <div class="course-top">
            <div class="course-cover">
              <span>{{ (c.courseName || '课').slice(0, 1) }}</span>
            </div>
            <div style="flex: 1; min-width: 0">
              <div class="course-name">{{ c.courseName }}</div>
              <div class="muted" style="font-size: 12px">{{ c.courseCode }} · {{ c.semester }}</div>
            </div>
            <el-tag :type="COURSE_TYPE[c.courseType]?.type" size="small" effect="plain">{{ COURSE_TYPE[c.courseType]?.text || '课程' }}</el-tag>
          </div>

          <div class="course-info">
            <div><span class="muted">教学班</span>{{ c.teachingClassName }}</div>
            <div><span class="muted">授课教师</span>{{ c.teacherName }}<span v-if="c.teacherTitle" class="muted"> · {{ c.teacherTitle }}</span></div>
            <div><span class="muted">学分 / 学时</span>{{ c.credit }} 学分 · {{ c.totalHours }} 学时</div>
            <div><span class="muted">选课时间</span>{{ shortDate(c.selectTime) }}</div>
          </div>

          <div class="progress-line">
            <span>作业进度</span>
            <b>已交 {{ c.submittedCount }} / 共 {{ c.homeworkCount }} 次</b>
          </div>

          <div class="course-actions">
            <el-button type="primary" plain size="small" @click="router.push(`/student/courses/${c.id}`)">课程详情</el-button>
            <el-button type="primary" size="small" @click="router.push({ path: '/student/homeworks', query: { teachingClassId: c.id } })">课程作业</el-button>
          </div>
        </div>
      </div>

      <div class="pager" v-if="total > query.size">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" layout="total, prev, pager, next" background @change="load" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.course-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}
.course-card {
  background: #fff;
  border: 1px solid #e6ebf5;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  transition: box-shadow 0.15s, transform 0.15s;
}
.course-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.08);
}
.course-top {
  display: flex;
  align-items: center;
  gap: 10px;
}
.course-cover {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  background: linear-gradient(135deg, #2f6bff, #7cc0ff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
  flex-shrink: 0;
}
.course-name {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.course-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: #334155;
}
.course-info .muted {
  display: inline-block;
  width: 76px;
  font-size: 12px;
}
.progress-line {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  padding: 8px 10px;
  background: #f8fafc;
  border-radius: 8px;
  color: #334155;
}
.course-actions {
  display: flex;
  gap: 8px;
}
.course-actions .el-button {
  flex: 1;
  margin: 0;
}
@media (max-width: 1199px) {
  .course-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 767px) {
  .course-grid {
    grid-template-columns: 1fr;
  }
}
</style>