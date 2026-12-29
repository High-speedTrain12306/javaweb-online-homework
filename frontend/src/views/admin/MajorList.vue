<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { createMajor, deleteMajor, pageMajors, updateMajor } from '@/api/admin'
import { getColleges } from '@/api/common'
import { cleanParams, shortTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const colleges = ref([])
const query = reactive({ collegeId: null, keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await pageMajors(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { query.collegeId = null; query.keyword = ''; query.page = 1; load() }

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ collegeId: null, majorCode: '', majorName: '', degree: '工学学士', duration: 4 })
const rules = {
  collegeId: [{ required: true, message: '请选择所属学院', trigger: 'change' }],
  majorCode: [{ required: true, message: '请输入专业代码', trigger: 'blur' }],
  majorName: [{ required: true, message: '请输入专业名称', trigger: 'blur' }],
  duration: [{ required: true, message: '请输入学制', trigger: 'blur' }],
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { collegeId: query.collegeId || null, majorCode: '', majorName: '', degree: '工学学士', duration: 4 })
  dialogVisible.value = true
}
function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { collegeId: row.collegeId, majorCode: row.majorCode, majorName: row.majorName, degree: row.degree || '', duration: row.duration || 4 })
  dialogVisible.value = true
}
async function submit() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { return }
  saving.value = true
  try {
    const payload = { ...form, duration: Number(form.duration) }
    if (editingId.value) {
      await updateMajor(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createMajor(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } catch { /* 拦截器已提示 */ } finally { saving.value = false }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除专业「${row.majorName}」吗？`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await deleteMajor(row.id)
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
        <h2>专业管理</h2>
        <p class="sub">维护各学院下设专业及学制信息</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新增专业</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.collegeId" placeholder="全部学院" clearable style="width: 200px" @change="search">
          <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索专业代码 / 名称" clearable style="width: 220px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="majorCode" label="专业代码" width="110" />
        <el-table-column prop="majorName" label="专业名称" min-width="150" />
        <el-table-column prop="collegeName" label="所属学院" min-width="170" />
        <el-table-column prop="degree" label="授予学位" width="120" />
        <el-table-column prop="duration" label="学制(年)" width="90" />
        <el-table-column label="创建时间" width="160" class-name="hide-sm">
          <template #default="{ row }">{{ shortTime(row.createTime) }}</template>
        </el-table-column>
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑专业' : '新增专业'" width="480px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="所属学院" prop="collegeId">
          <el-select v-model="form.collegeId" placeholder="请选择学院" style="width: 100%">
            <el-option v-for="c in colleges" :key="c.id" :label="c.collegeName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="专业代码" prop="majorCode">
          <el-input v-model="form.majorCode" maxlength="20" placeholder="如 CS01" />
        </el-form-item>
        <el-form-item label="专业名称" prop="majorName">
          <el-input v-model="form.majorName" maxlength="50" placeholder="如 计算机科学与技术" />
        </el-form-item>
        <el-form-item label="授予学位">
          <el-input v-model="form.degree" maxlength="20" placeholder="如 工学学士" />
        </el-form-item>
        <el-form-item label="学制(年)" prop="duration">
          <el-input-number v-model="form.duration" :min="2" :max="10" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>