<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  createTeachingClass, deleteTeachingClass, getUserOptions, pageCourses, pageTeachingClasses, updateTeachingClass,
} from '@/api/admin'
import { getColleges, getSemesters } from '@/api/common'
import { CLASS_STATUS, cleanParams } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const colleges = ref([])
const semesters = ref([])
const teachers = ref([])
const courses = ref([])
const query = reactive({ semester: '', collegeId: null, teacherId: null, keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await pageTeachingClasses(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { Object.assign(query, { semester: '', collegeId: null, teacherId: null, keyword: '', page: 1 }); load() }

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({
  classCode: '', teachingClassName: '', courseId: null, teacherId: null, semester: '2026-2027-1',
  capacity: 60, status: 1, remark: '',
})
const rules = {
  classCode: [{ required: true, message: '请输入教学班编号', trigger: 'blur' }],
  teachingClassName: [{ required: true, message: '请输入教学班名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  teacherId: [{ required: true, message: '请选择授课教师', trigger: 'change' }],
  semester: [{ required: true, message: '请选择学期', trigger: 'change' }],
  capacity: [{ required: true, message: '请输入容量', trigger: 'blur' }],
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { classCode: '', teachingClassName: '', courseId: null, teacherId: null, semester: semesters.value[0] || '2026-2027-1', capacity: 60, status: 1, remark: '' })
  dialogVisible.value = true
}
function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    classCode: row.classCode, teachingClassName: row.teachingClassName, courseId: row.courseId, teacherId: row.teacherId,
    semester: row.semester, capacity: row.capacity, status: row.status ?? 1, remark: row.remark || '',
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
      await updateTeachingClass(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createTeachingClass(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } catch { /* 拦截器已提示 */ } finally { saving.value = false }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除教学班「${row.teachingClassName}」吗？有选课学生或作业时不可删除。`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await deleteTeachingClass(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && query.page > 1) query.page--
    load()
  } catch { /* 被引用时 409 会弹出提示 */ }
}

onMounted(async () => {
  try {
    const [cs, ss, ts, cp] = await Promise.all([
      getColleges(), getSemesters(), getUserOptions({ role: 'TEACHER' }), pageCourses({ page: 1, size: 50 }),
    ])
    colleges.value = cs
    semesters.value = ss
    teachers.value = ts
    courses.value = cp.list
  } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>教学班管理</h2>
        <p class="sub">教学班是某学期某教师开设的一门课（开课实例），学生选课进入教学班</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新增教学班</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.semester" placeholder="全部学期" clearable style="width: 150px" @change="search">
          <el-option v-for="s in semesters" :key="s" :label="s" :value="s" />
        </el-select>
        <el-select v-model="query.collegeId" placeholder="全部学院" clearable style="width: 180px" @change="search">
          <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
        </el-select>
        <el-select v-model="query.teacherId" placeholder="全部教师" clearable filterable style="width: 160px" @change="search">
          <el-option v-for="t in teachers" :key="t.id" :label="`${t.realName}（${t.username}）`" :value="t.id" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索编号 / 名称 / 课程" clearable style="width: 200px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="classCode" label="教学班编号" width="160" />
        <el-table-column label="教学班名称" min-width="190">
          <template #default="{ row }">
            <span class="link" @click="router.push(`/admin/teaching-classes/${row.id}`)">{{ row.teachingClassName }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" width="120" />
        <el-table-column prop="teacherName" label="教师" width="90" />
        <el-table-column prop="semester" label="学期" width="120" class-name="hide-sm" />
        <el-table-column label="选课/容量" width="96">
          <template #default="{ row }">{{ row.selectedCount }} / {{ row.capacity }}</template>
        </el-table-column>
        <el-table-column prop="homeworkCount" label="作业数" width="84" />
        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="CLASS_STATUS[row.status]?.type" size="small" effect="plain">{{ CLASS_STATUS[row.status]?.text || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/admin/teaching-classes/${row.id}`)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑教学班' : '新增教学班'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="教学班编号" prop="classCode">
          <el-input v-model="form.classCode" maxlength="30" placeholder="如 TC-2026-2027-1-009" />
        </el-form-item>
        <el-form-item label="教学班名称" prop="teachingClassName">
          <el-input v-model="form.teachingClassName" maxlength="100" placeholder="如 数据结构（计科2401班）" />
        </el-form-item>
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="form.courseId" placeholder="请选择课程" filterable style="width: 100%">
            <el-option v-for="c in courses" :key="c.id" :label="`${c.courseName}（${c.courseCode}）`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="授课教师" prop="teacherId">
          <el-select v-model="form.teacherId" placeholder="请选择教师" filterable style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="`${t.realName}（${t.username}）`" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="学期" prop="semester">
          <el-select v-model="form.semester" placeholder="选择或输入学期" filterable allow-create default-first-option style="width: 100%">
            <el-option v-for="s in semesters" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="容量" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" :max="500" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="0">未开课</el-radio>
            <el-radio :value="1">进行中</el-radio>
            <el-radio :value="2">已结课</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>