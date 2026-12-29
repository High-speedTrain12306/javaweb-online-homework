<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Search } from '@element-plus/icons-vue'
import { getTeacherClass, getTeacherClassGrades, getTeacherClassStudents } from '@/api/teacher'
import { CLASS_STATUS, cleanParams, GENDER, shortTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const classId = Number(route.params.id)

const activeTab = ref(route.query.tab === 'grades' ? 'grades' : 'students')
const detail = ref(null)
const loadingDetail = ref(true)

async function loadDetail() {
  loadingDetail.value = true
  try { detail.value = await getTeacherClass(classId) } catch { /* 拦截器已提示 */ } finally { loadingDetail.value = false }
}

// ---------- 学生名单 ----------
const stuLoading = ref(false)
const students = ref([])
const stuTotal = ref(0)
const stuQuery = reactive({ keyword: '', page: 1, size: 10 })
async function loadStudents() {
  stuLoading.value = true
  try {
    const data = await getTeacherClassStudents(classId, cleanParams(stuQuery))
    students.value = data.list
    stuTotal.value = data.total
  } catch { /* ignore */ } finally { stuLoading.value = false }
}
function searchStudents() { stuQuery.page = 1; loadStudents() }

// ---------- 成绩汇总 ----------
const gradeLoading = ref(false)
const grades = ref([])
const gradeTotal = ref(0)
const gradeQuery = reactive({ page: 1, size: 10 })
async function loadGrades() {
  gradeLoading.value = true
  try {
    const data = await getTeacherClassGrades(classId, gradeQuery)
    grades.value = data.list
    gradeTotal.value = data.total
  } catch { /* ignore */ } finally { gradeLoading.value = false }
}const hwCols = computed(() => grades.value[0]?.scores || [])

function onTabChange() {
  if (activeTab.value === 'grades' && !grades.value.length) loadGrades()
  router.replace({ query: activeTab.value === 'grades' ? { tab: 'grades' } : {} })
}

onMounted(() => {
  loadDetail()
  loadStudents()
  if (activeTab.value === 'grades') loadGrades()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="router.push('/teacher/classes')">返回我的教学班</el-button>
        <h2 style="margin-top: 6px">{{ detail?.teachingClassName || '教学班详情' }}</h2>
        <p class="sub">{{ detail?.courseName }}（{{ detail?.classCode }}）· {{ detail?.semester }}</p>
      </div>
    </div>

    <el-card class="panel-card" shadow="never" v-loading="loadingDetail">
      <el-descriptions v-if="detail" :column="4" border size="small">
        <el-descriptions-item label="教学班编号">{{ detail.classCode }}</el-descriptions-item>
        <el-descriptions-item label="课程">{{ detail.courseName }}（{{ detail.courseCode }}）</el-descriptions-item>
        <el-descriptions-item label="选课 / 容量">{{ detail.selectedCount }} / {{ detail.capacity }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="CLASS_STATUS[detail.status]?.type" size="small">{{ CLASS_STATUS[detail.status]?.text }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card class="panel-card" shadow="never">
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane label="学生名单" name="students">
          <div class="toolbar">
            <el-input v-model="stuQuery.keyword" placeholder="搜索学号 / 姓名" clearable style="width: 220px" @keyup.enter="searchStudents" @clear="searchStudents" />
            <el-button type="primary" :icon="Search" @click="searchStudents">查询</el-button>
          </div>
          <el-table v-loading="stuLoading" :data="students" stripe>
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="realName" label="姓名" width="100" />
            <el-table-column label="性别" width="70">
              <template #default="{ row }">{{ GENDER[row.gender] || '—' }}</template>
            </el-table-column>
            <el-table-column prop="majorName" label="专业" min-width="130" />
            <el-table-column prop="className" label="行政班" width="110" />
            <el-table-column prop="phone" label="手机" width="130" class-name="hide-sm">
              <template #default="{ row }">{{ row.phone || '—' }}</template>
            </el-table-column>
            <el-table-column label="选课时间" width="150" class-name="hide-sm">
              <template #default="{ row }">{{ shortTime(row.selectTime) }}</template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination v-model:current-page="stuQuery.page" v-model:page-size="stuQuery.size" :total="stuTotal" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="loadStudents" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="成绩汇总" name="grades">
          <p class="form-tip" style="margin-bottom: 10px">均分只统计已批改（状态为“已批改”）的作业得分；待批改、已退回与未交不计入。</p>
          <div v-if="!gradeLoading && grades.length && !hwCols.length" class="muted" style="padding: 12px 0">该教学班暂无已发布的作业。</div>
          <el-table v-loading="gradeLoading" :data="grades" stripe>
            <el-table-column prop="studentNo" label="学号" width="110" fixed="left" />
            <el-table-column prop="realName" label="姓名" width="84" fixed="left" />
            <el-table-column prop="className" label="行政班" width="100" class-name="hide-sm" />
            <el-table-column v-for="col in hwCols" :key="col.homeworkId" :label="col.title" min-width="140">
              <template #default="{ row }">
                <template v-for="item in row.scores" :key="item.homeworkId">
                  <template v-if="item.homeworkId === col.homeworkId">
                    <template v-if="item.statusCode === 'UNSUBMITTED'"><span class="muted">未交</span></template>
                    <template v-else-if="item.statusCode === 'PENDING'"><el-tag size="small" type="warning" effect="plain">待批改</el-tag></template>
                    <template v-else-if="item.statusCode === 'RETURNED'"><el-tag size="small" type="danger" effect="plain">已退回</el-tag></template>
                    <template v-else>
                      <b>{{ item.score ?? '—' }}</b><span class="muted"> / {{ item.totalScore }}</span>
                      <el-tag v-if="item.isLate === 1" size="small" type="warning" effect="plain" style="margin-left: 4px">迟交</el-tag>
                    </template>
                  </template>
                </template>
              </template>
            </el-table-column>
            <el-table-column label="已批改" width="70">
              <template #default="{ row }">{{ row.gradedCount }} / {{ row.totalHomeworks }}</template>
            </el-table-column>
            <el-table-column label="均分" width="80" fixed="right">
              <template #default="{ row }">
                <b v-if="row.avgScore != null" style="color: #2f6bff">{{ row.avgScore }}</b>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination v-model:current-page="gradeQuery.page" v-model:page-size="gradeQuery.size" :total="gradeTotal" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="loadGrades" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>