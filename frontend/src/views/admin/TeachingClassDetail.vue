<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Plus, Search, UploadFilled } from '@element-plus/icons-vue'
import {
  addClassStudents, batchAddClassStudents, getClassStudents, getStudentCandidates, getTeachingClass, removeClassStudent,
} from '@/api/admin'
import { getClasses } from '@/api/common'
import { CLASS_STATUS, cleanParams, GENDER, shortTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const classId = Number(route.params.id)

const detail = ref(null)
const loading = ref(true)

async function loadDetail() {
  loading.value = true
  try {
    detail.value = await getTeachingClass(classId)
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}

// ---------- 学生名单 ----------
const stuLoading = ref(false)
const students = ref([])
const stuTotal = ref(0)
const stuQuery = reactive({ keyword: '', page: 1, size: 10 })

async function loadStudents() {
  stuLoading.value = true
  try {
    const data = await getClassStudents(classId, cleanParams(stuQuery))
    students.value = data.list
    stuTotal.value = data.total
  } catch { /* ignore */ } finally { stuLoading.value = false }
}
function searchStudents() { stuQuery.page = 1; loadStudents() }

async function removeStudent(row) {
  try {
    await ElMessageBox.confirm(`确定将「${row.realName}（${row.studentNo}）」移出本教学班吗？`, '移除确认', { type: 'warning', confirmButtonText: '移除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await removeClassStudent(classId, row.studentId)
    ElMessage.success('已移除')
    loadDetail()
    loadStudents()
  } catch { /* ignore */ }
}

// ---------- 添加学生弹窗 ----------
const addVisible = ref(false)
const allClasses = ref([])
const candLoading = ref(false)
const candidates = ref([])
const candTotal = ref(0)
const candQuery = reactive({ classId: null, keyword: '', page: 1, size: 10 })
const selectedCands = ref([])
const adding = ref(false)

async function openAdd() {
  addVisible.value = true
  selectedCands.value = []
  Object.assign(candQuery, { classId: null, keyword: '', page: 1, size: 10 })
  if (!allClasses.value.length) {
    try { allClasses.value = await getClasses() } catch { /* ignore */ }
  }
  loadCandidates()
}
async function loadCandidates() {
  candLoading.value = true
  try {
    const data = await getStudentCandidates(classId, cleanParams(candQuery))
    candidates.value = data.list
    candTotal.value = data.total
  } catch { /* ignore */ } finally { candLoading.value = false }
}
function searchCandidates() { candQuery.page = 1; loadCandidates() }
function onCandSelection(rows) { selectedCands.value = rows }

async function confirmAdd() {
  if (!selectedCands.value.length) {
    ElMessage.warning('请先勾选要添加的学生')
    return
  }
  adding.value = true
  try {
    const res = await addClassStudents(classId, selectedCands.value.map((r) => r.studentId))
    ElMessage.success(`添加完成：新增 ${res.addedCount} 人，跳过 ${res.skippedCount} 人`)
    addVisible.value = false
    loadDetail()
    loadStudents()
  } catch { /* 超容量等 409 由拦截器提示 */ } finally { adding.value = false }
}

// ---------- 按行政班批量导入 ----------
const batchVisible = ref(false)
const batchClassIds = ref([])
const batching = ref(false)
async function openBatch() {
  batchVisible.value = true
  batchClassIds.value = []
  if (!allClasses.value.length) {
    try { allClasses.value = await getClasses() } catch { /* ignore */ }
  }
}
async function confirmBatch() {
  if (!batchClassIds.value.length) {
    ElMessage.warning('请至少选择一个行政班')
    return
  }
  batching.value = true
  try {
    const res = await batchAddClassStudents(classId, batchClassIds.value)
    ElMessage.success(`导入完成：新增 ${res.addedCount} 人，跳过已存在 ${res.skippedCount} 人`)
    batchVisible.value = false
    loadDetail()
    loadStudents()
  } catch { /* ignore */ } finally { batching.value = false }
}

onMounted(() => {
  loadDetail()
  loadStudents()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="router.push('/admin/teaching-classes')">返回教学班列表</el-button>
        <h2 style="margin-top: 6px">{{ detail?.teachingClassName || '教学班详情' }}</h2>
        <p class="sub">查看教学班信息并管理选课学生名单</p>
      </div>
      <div class="actions">
        <el-button :icon="UploadFilled" @click="openBatch">按行政班导入</el-button>
        <el-button type="primary" :icon="Plus" @click="openAdd">添加学生</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never" v-loading="loading">
      <template #header>基本信息</template>
      <el-descriptions v-if="detail" :column="3" border size="small">
        <el-descriptions-item label="教学班编号">{{ detail.classCode }}</el-descriptions-item>
        <el-descriptions-item label="教学班名称">{{ detail.teachingClassName }}</el-descriptions-item>
        <el-descriptions-item label="学期">{{ detail.semester }}</el-descriptions-item>
        <el-descriptions-item label="课程">{{ detail.courseName }}（{{ detail.courseCode }}）</el-descriptions-item>
        <el-descriptions-item label="授课教师">{{ detail.teacherName }}（{{ detail.teacherNo }}）</el-descriptions-item>
        <el-descriptions-item label="选课 / 容量">{{ detail.selectedCount }} / {{ detail.capacity }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="CLASS_STATUS[detail.status]?.type" size="small">{{ CLASS_STATUS[detail.status]?.text }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="作业数">{{ detail.homeworkCount }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ detail.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card class="panel-card" shadow="never">
      <template #header>选课学生名单（{{ stuTotal }} 人）</template>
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
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="removeStudent(row)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="stuQuery.page" v-model:page-size="stuQuery.size" :total="stuTotal" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="loadStudents" />
      </div>
    </el-card>

    <!-- 添加学生 -->
    <el-dialog v-model="addVisible" title="添加学生" width="820px" destroy-on-close>
      <div class="toolbar">
        <el-select v-model="candQuery.classId" placeholder="按行政班筛选" clearable style="width: 170px" @change="searchCandidates">
          <el-option v-for="c in allClasses" :key="c.id" :label="c.className" :value="c.id" />
        </el-select>
        <el-input v-model="candQuery.keyword" placeholder="搜索学号 / 姓名" clearable style="width: 190px" @keyup.enter="searchCandidates" @clear="searchCandidates" />
        <el-button type="primary" :icon="Search" @click="searchCandidates">查询</el-button>
      </div>
      <el-table v-loading="candLoading" :data="candidates" height="340" @selection-change="onCandSelection">
        <el-table-column type="selection" width="46" />
        <el-table-column prop="studentNo" label="学号" width="110" />
        <el-table-column prop="realName" label="姓名" width="90" />
        <el-table-column prop="majorName" label="专业" min-width="130" />
        <el-table-column prop="className" label="行政班" width="110" />
        <el-table-column prop="email" label="邮箱" min-width="150" class-name="hide-sm" />
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="candQuery.page" v-model:page-size="candQuery.size" :total="candTotal" layout="total, prev, pager, next" small background @change="loadCandidates" />
      </div>
      <template #footer>
        <span class="muted" style="margin-right: 12px">已选 {{ selectedCands.length }} 人</span>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :loading="adding" :disabled="!selectedCands.length" @click="confirmAdd">确定添加</el-button>
      </template>
    </el-dialog>

    <!-- 按行政班批量导入 -->
    <el-dialog v-model="batchVisible" title="按行政班批量导入学生" width="520px" destroy-on-close>
      <p class="form-tip" style="margin-bottom: 12px">将所选行政班下全部启用状态的学生加入本教学班，已在本班的学生会自动跳过；超出容量时不会导入。</p>
      <el-checkbox-group v-model="batchClassIds" class="batch-grid">
        <el-checkbox v-for="c in allClasses" :key="c.id" :value="c.id" border>{{ c.className }}（{{ c.grade }}级）</el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" :loading="batching" :disabled="!batchClassIds.length" @click="confirmBatch">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.batch-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.batch-grid .el-checkbox {
  margin-right: 0;
  width: 100%;
}

@media (max-width: 767px) {
  .batch-grid {
    grid-template-columns: 1fr;
  }
}
</style>