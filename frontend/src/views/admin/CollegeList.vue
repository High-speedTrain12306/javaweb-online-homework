<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { createCollege, deleteCollege, pageColleges, updateCollege } from '@/api/admin'
import { cleanParams, shortTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await pageColleges(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}
function search() { query.page = 1; load() }
function reset() { query.keyword = ''; query.page = 1; load() }

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const form = reactive({ collegeCode: '', collegeName: '', dean: '', sortOrder: 0 })
const rules = {
  collegeCode: [{ required: true, message: '请输入学院代码', trigger: 'blur' }],
  collegeName: [{ required: true, message: '请输入学院名称', trigger: 'blur' }],
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { collegeCode: '', collegeName: '', dean: '', sortOrder: 0 })
  dialogVisible.value = true
}
function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { collegeCode: row.collegeCode, collegeName: row.collegeName, dean: row.dean || '', sortOrder: row.sortOrder ?? 0 })
  dialogVisible.value = true
}
async function submit() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { return }
  saving.value = true
  try {
    const payload = { ...form, sortOrder: Number(form.sortOrder) || 0 }
    if (editingId.value) {
      await updateCollege(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createCollege(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}
async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除学院「${row.collegeName}」吗？`, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await deleteCollege(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && query.page > 1) query.page--
    load()
  } catch { /* 被引用时 409 会弹出提示 */ }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>学院管理</h2>
        <p class="sub">维护学校下属学院，学院下挂专业</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新增学院</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索学院代码 / 名称" clearable style="width: 240px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="collegeCode" label="学院代码" width="120" />
        <el-table-column prop="collegeName" label="学院名称" min-width="180" />
        <el-table-column prop="dean" label="院长" min-width="100">
          <template #default="{ row }">{{ row.dean || '—' }}</template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑学院' : '新增学院'" width="480px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="学院代码" prop="collegeCode">
          <el-input v-model="form.collegeCode" maxlength="20" placeholder="如 CS" />
        </el-form-item>
        <el-form-item label="学院名称" prop="collegeName">
          <el-input v-model="form.collegeName" maxlength="50" placeholder="如 计算机科学与技术学院" />
        </el-form-item>
        <el-form-item label="院长">
          <el-input v-model="form.dean" maxlength="50" placeholder="选填" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>