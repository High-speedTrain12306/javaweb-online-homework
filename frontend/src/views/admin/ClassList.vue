<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { createClass, deleteClass, pageClasses, updateClass } from '@/api/admin'
import { getColleges, getMajors } from '@/api/common'
import { cleanParams } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const colleges = ref([])
const majors = ref([])
const query = reactive({ majorId: null, grade: null, keyword: '', page: 1, size: 10 })
const gradeOptions = [2024, 2025, 2026, 2027]

async function load() {
  loading.value = true
  try {
    const data = await pageClasses(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { query.majorId = null; query.grade = null; query.keyword = ''; query.page = 1; load() }

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ collegeId: null, majorId: null, className: '', grade: 2024, counselor: '' })
const formMajors = ref([])
const rules = {
  majorId: [{ required: true, message: '请选择所属专业', trigger: 'change' }],
  className: [{ required: true, message: '请输入班级名称', trigger: 'blur' }],
  grade: [{ required: true, message: '请选择年级', trigger: 'change' }],
}

async function onCollegeChange(cid) {
  form.majorId = null
  formMajors.value = cid ? await getMajors(cid) : []
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { collegeId: null, majorId: null, className: '', grade: 2024, counselor: '' })
  formMajors.value = []
  dialogVisible.value = true
}
async function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { collegeId: row.collegeId || null, majorId: row.majorId, className: row.className, grade: row.grade, counselor: row.counselor || '' })
  formMajors.value = row.collegeId ? await getMajors(row.collegeId) : []
  dialogVisible.value = true
}
async function submit() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { return }
  saving.value = true
  try {
    const payload = { majorId: form.majorId, className: form.className, grade: Number(form.grade), counselor: form.counselor }
    if (editingId.value) {
      await updateClass(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createClass(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } catch { /* 拦截器已提示 */ } finally { saving.value = false }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除行政班「${row.className}」吗？`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await deleteClass(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && query.page > 1) query.page--
    load()
  } catch { /* 被引用时 409 会弹出提示 */ }
}

onMounted(async () => {
  try {
    ;[colleges.value, majors.value] = await Promise.all([getColleges(), getMajors()])
  } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>行政班管理</h2>
        <p class="sub">维护专业下的行政班（自然班），学生归属行政班</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新增行政班</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.majorId" placeholder="全部专业" clearable style="width: 200px" @change="search">
          <el-option v-for="m in majors" :key="m.id" :label="m.majorName" :value="m.id" />
        </el-select>
        <el-select v-model="query.grade" placeholder="全部年级" clearable style="width: 130px" @change="search">
          <el-option v-for="g in gradeOptions" :key="g" :label="g + ' 级'" :value="g" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索班级名称" clearable style="width: 200px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="className" label="班级名称" min-width="130" />
        <el-table-column prop="grade" label="年级" width="90" />
        <el-table-column prop="majorName" label="所属专业" min-width="140" />
        <el-table-column prop="collegeName" label="所属学院" min-width="170" class-name="hide-sm" />
        <el-table-column prop="counselor" label="辅导员" min-width="100">
          <template #default="{ row }">{{ row.counselor || '—' }}</template>
        </el-table-column>
        <el-table-column prop="studentCount" label="学生数" width="90" />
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑行政班' : '新增行政班'" width="480px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="所属学院">
          <el-select v-model="form.collegeId" placeholder="先选学院（用于筛选专业）" clearable style="width: 100%" @change="onCollegeChange">
            <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属专业" prop="majorId">
          <el-select v-model="form.majorId" placeholder="请选择专业" style="width: 100%">
            <el-option v-for="m in formMajors" :key="m.id" :label="m.majorName" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级名称" prop="className">
          <el-input v-model="form.className" maxlength="50" placeholder="如 计科2401班" />
        </el-form-item>
        <el-form-item label="年级" prop="grade">
          <el-select v-model="form.grade" placeholder="请选择" style="width: 100%">
            <el-option v-for="g in gradeOptions" :key="g" :label="g + ' 级'" :value="g" />
            <el-option v-for="g in [2022, 2023]" :key="g" :label="g + ' 级'" :value="g" />
          </el-select>
        </el-form-item>
        <el-form-item label="辅导员">
          <el-input v-model="form.counselor" maxlength="50" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>