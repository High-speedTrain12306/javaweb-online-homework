<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  createUser, deleteUser, pageUsers, resetUserPassword, updateUser, updateUserStatus,
} from '@/api/admin'
import { getClasses, getColleges, getMajors } from '@/api/common'
import { cleanParams, GENDER, ROLE_LABEL, ROLE_TAG, shortTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const colleges = ref([])
const filterMajors = ref([])
const filterClasses = ref([])
const query = reactive({ role: '', collegeId: null, majorId: null, classId: null, status: null, keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await pageUsers(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
async function reset() {
  Object.assign(query, { role: '', collegeId: null, majorId: null, classId: null, status: null, keyword: '', page: 1 })
  try {
    ;[filterMajors.value, filterClasses.value] = await Promise.all([getMajors(), getClasses()])
  } catch { /* ignore */ }
  load()
}
async function onFilterCollege(cid) {
  query.majorId = null
  query.classId = null
  filterClasses.value = []
  filterMajors.value = cid ? await getMajors(cid) : await getMajors()
  search()
}
async function onFilterMajor(mid) {
  query.classId = null
  filterClasses.value = mid ? await getClasses(mid) : await getClasses()
  search()
}

// ---------- 新增 / 编辑 ----------
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const formMajors = ref([])
const formClasses = ref([])
const form = reactive({
  username: '', realName: '', role: 'STUDENT', gender: 1, phone: '', email: '',
  collegeId: null, majorId: null, classId: null, title: '',
})
const rules = computed(() => ({
  username: editingId.value ? [] : [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 50, message: '用户名长度 2~50 位', trigger: 'blur' },
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  collegeId: ['TEACHER', 'STUDENT'].includes(form.role) ? [{ required: true, message: '请选择所属学院', trigger: 'change' }] : [],
  majorId: form.role === 'STUDENT' ? [{ required: true, message: '请选择专业', trigger: 'change' }] : [],
  classId: form.role === 'STUDENT' ? [{ required: true, message: '请选择行政班', trigger: 'change' }] : [],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
}))

async function onFormCollegeChange(cid) {
  form.majorId = null
  form.classId = null
  formClasses.value = []
  formMajors.value = cid ? await getMajors(cid) : []
}
async function onFormMajorChange(mid) {
  form.classId = null
  formClasses.value = mid ? await getClasses(mid) : []
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { username: '', realName: '', role: 'STUDENT', gender: 1, phone: '', email: '', collegeId: null, majorId: null, classId: null, title: '' })
  formMajors.value = []
  formClasses.value = []
  dialogVisible.value = true
}
async function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    username: row.username, realName: row.realName, role: row.role, gender: row.gender ?? 0,
    phone: row.phone || '', email: row.email || '', collegeId: row.collegeId || null,
    majorId: row.majorId || null, classId: row.classId || null, title: row.title || '',
  })
  formMajors.value = row.collegeId ? await getMajors(row.collegeId) : []
  formClasses.value = row.majorId ? await getClasses(row.majorId) : []
  dialogVisible.value = true
}
async function submit() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { return }
  saving.value = true
  try {
    const isStudent = form.role === 'STUDENT'
    const isTeacher = form.role === 'TEACHER'
    const payload = {
      username: form.username.trim(),
      realName: form.realName.trim(),
      role: form.role,
      gender: form.gender,
      phone: form.phone || null,
      email: form.email || null,
      collegeId: isStudent || isTeacher ? form.collegeId : null,
      majorId: isStudent ? form.majorId : null,
      classId: isStudent ? form.classId : null,
      title: isTeacher ? form.title || null : null,
    }
    if (editingId.value) {
      await updateUser(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createUser(payload)
      ElMessage.success('新增成功，初始密码为 123456')
    }
    dialogVisible.value = false
    load()
  } catch { /* 拦截器已提示 */ } finally { saving.value = false }
}

// ---------- 启停 / 重置密码 / 删除 ----------
async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(`确定${next === 1 ? '启用' : '禁用'}账号「${row.realName}（${row.username}）」吗？`, '提示', { type: 'warning' })
  } catch { return }
  try {
    await updateUserStatus(row.id, next)
    ElMessage.success(next === 1 ? '已启用' : '已禁用')
    load()
  } catch { /* ignore */ }
}
async function resetPwd(row) {
  try {
    await ElMessageBox.confirm(`确定将「${row.realName}（${row.username}）」的密码重置为 123456 吗？`, '重置密码', { type: 'warning' })
  } catch { return }
  try {
    await resetUserPassword(row.id)
    ElMessage.success('密码已重置为 123456')
  } catch { /* ignore */ }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.realName}（${row.username}）」吗？删除后不可恢复。`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await deleteUser(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && query.page > 1) query.page--
    load()
  } catch { /* ignore */ }
}

onMounted(async () => {
  try {
    colleges.value = await getColleges()
    ;[filterMajors.value, filterClasses.value] = await Promise.all([getMajors(), getClasses()])
  } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>用户管理</h2>
        <p class="sub">统一管理管理员、教师与学生账号；新增账号默认密码 123456</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新增用户</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.role" placeholder="全部角色" clearable style="width: 130px" @change="search">
          <el-option label="管理员" value="ADMIN" />
          <el-option label="教师" value="TEACHER" />
          <el-option label="学生" value="STUDENT" />
        </el-select>
        <el-select v-model="query.collegeId" placeholder="全部学院" clearable style="width: 190px" @change="onFilterCollege">
          <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
        </el-select>
        <el-select v-model="query.majorId" placeholder="全部专业" clearable style="width: 160px" @change="onFilterMajor">
          <el-option v-for="m in filterMajors" :key="m.id" :label="m.majorName" :value="m.id" />
        </el-select>
        <el-select v-model="query.classId" placeholder="全部行政班" clearable style="width: 150px" @change="search">
          <el-option v-for="c in filterClasses" :key="c.id" :label="c.className" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 120px" @change="search">
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索用户名 / 姓名" clearable style="width: 190px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column label="角色" width="86">
          <template #default="{ row }">
            <el-tag :type="ROLE_TAG[row.role]" size="small" effect="plain">{{ ROLE_LABEL[row.role] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="collegeName" label="学院" min-width="150">
          <template #default="{ row }">{{ row.collegeName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="majorName" label="专业" min-width="120" class-name="hide-sm">
          <template #default="{ row }">{{ row.majorName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="className" label="行政班" width="110" class-name="hide-sm">
          <template #default="{ row }">{{ row.className || '—' }}</template>
        </el-table-column>
        <el-table-column prop="title" label="职称" width="90" class-name="hide-sm">
          <template #default="{ row }">{{ row.title || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最近登录" width="150" class-name="hide-sm">
          <template #default="{ row }">{{ shortTime(row.lastLoginTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="toggleStatus(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
            <el-button link type="primary" @click="resetPwd(row)">重置密码</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑用户' : '新增用户'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="角色" prop="role">
          <el-radio-group v-model="form.role" :disabled="!!editingId">
            <el-radio-button value="STUDENT">学生</el-radio-button>
            <el-radio-button value="TEACHER">教师</el-radio-button>
            <el-radio-button value="ADMIN">管理员</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="!!editingId" maxlength="50" :placeholder="form.role === 'STUDENT' ? '学号，如 11408049' : form.role === 'TEACHER' ? '工号，如 JXUST007' : '登录账号'" />
          <div v-if="!editingId" class="form-tip">初始密码 123456；用户名创建后不可修改</div>
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" maxlength="50" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="form.gender">
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <template v-if="form.role !== 'ADMIN'">
          <el-form-item label="所属学院" prop="collegeId">
            <el-select v-model="form.collegeId" placeholder="请选择学院" style="width: 100%" @change="onFormCollegeChange">
              <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
            </el-select>
          </el-form-item>
        </template>
        <template v-if="form.role === 'TEACHER'">
          <el-form-item label="职称">
            <el-input v-model="form.title" maxlength="30" placeholder="如 讲师 / 副教授 / 教授" />
          </el-form-item>
        </template>
        <template v-if="form.role === 'STUDENT'">
          <el-form-item label="专业" prop="majorId">
            <el-select v-model="form.majorId" placeholder="请先选择学院" style="width: 100%" @change="onFormMajorChange">
              <el-option v-for="m in formMajors" :key="m.id" :label="m.majorName" :value="m.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="行政班" prop="classId">
            <el-select v-model="form.classId" placeholder="请先选择专业" style="width: 100%">
              <el-option v-for="c in formClasses" :key="c.id" :label="c.className" :value="c.id" />
            </el-select>
          </el-form-item>
        </template>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="20" placeholder="选填" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" maxlength="100" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>