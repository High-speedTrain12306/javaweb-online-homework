<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { createCourse, deleteCourse, pageCourses, updateCourse } from '@/api/admin'
import { getColleges } from '@/api/common'
import { cleanParams, COURSE_TYPE } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const colleges = ref([])
const query = reactive({ collegeId: null, courseType: null, keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await pageCourses(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { query.collegeId = null; query.courseType = null; query.keyword = ''; query.page = 1; load() }

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ courseCode: '', courseName: '', collegeId: null, courseType: 1, credit: 3, totalHours: 48, description: '' })
const rules = {
  courseCode: [{ required: true, message: '请输入课程代码', trigger: 'blur' }],
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  collegeId: [{ required: true, message: '请选择开课学院', trigger: 'change' }],
  courseType: [{ required: true, message: '请选择课程类型', trigger: 'change' }],
  credit: [{ required: true, message: '请输入学分', trigger: 'blur' }],
  totalHours: [{ required: true, message: '请输入总学时', trigger: 'blur' }],
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { courseCode: '', courseName: '', collegeId: query.collegeId || null, courseType: 1, credit: 3, totalHours: 48, description: '' })
  dialogVisible.value = true
}
function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    courseCode: row.courseCode, courseName: row.courseName, collegeId: row.collegeId, courseType: row.courseType,
    credit: Number(row.credit), totalHours: row.totalHours, description: row.description || '',
  })
  dialogVisible.value = true
}
async function submit() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { return }
  saving.value = true
  try {
    const payload = { ...form }
    if (editingId.value) {
      await updateCourse(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createCourse(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } catch { /* 拦截器已提示 */ } finally { saving.value = false }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除课程「${row.courseName}」吗？`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await deleteCourse(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && query.page > 1) query.page--
    load()
  } catch { /* 被引用时 409 会弹出提示 */ }
}

onMounted(async () => {
  try { colleges.value = await getColleges() } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>课程管理</h2>
        <p class="sub">维护课程库（课程代码、学分、学时、必修 / 选修），教学班在此基础上开班</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新增课程</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.collegeId" placeholder="全部开课学院" clearable style="width: 200px" @change="search">
          <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
        </el-select>
        <el-select v-model="query.courseType" placeholder="全部类型" clearable style="width: 130px" @change="search">
          <el-option label="必修" :value="1" />
          <el-option label="选修" :value="2" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索课程代码 / 名称" clearable style="width: 220px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="courseCode" label="课程代码" width="110" />
        <el-table-column prop="courseName" label="课程名称" min-width="150" />
        <el-table-column prop="collegeName" label="开课学院" min-width="170" />
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="COURSE_TYPE[row.courseType]?.type" size="small" effect="plain">{{ COURSE_TYPE[row.courseType]?.text || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="credit" label="学分" width="76" />
        <el-table-column prop="totalHours" label="总学时" width="86" />
        <el-table-column prop="classCount" label="教学班数" width="96" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑课程' : '新增课程'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="课程代码" prop="courseCode">
          <el-input v-model="form.courseCode" maxlength="20" placeholder="如 CS2006" />
        </el-form-item>
        <el-form-item label="课程名称" prop="courseName">
          <el-input v-model="form.courseName" maxlength="80" placeholder="如 编译原理" />
        </el-form-item>
        <el-form-item label="开课学院" prop="collegeId">
          <el-select v-model="form.collegeId" placeholder="请选择学院" style="width: 100%">
            <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="课程类型" prop="courseType">
          <el-radio-group v-model="form.courseType">
            <el-radio :value="1">必修</el-radio>
            <el-radio :value="2">选修</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="学分" prop="credit">
          <el-input-number v-model="form.credit" :min="0.5" :max="20" :step="0.5" :precision="1" />
        </el-form-item>
        <el-form-item label="总学时" prop="totalHours">
          <el-input-number v-model="form.totalHours" :min="1" :max="500" :step="8" />
        </el-form-item>
        <el-form-item label="课程简介">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>