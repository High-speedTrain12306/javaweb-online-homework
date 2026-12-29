<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Paperclip, Plus, Refresh, Search, Upload } from '@element-plus/icons-vue'
import {
  createHomework, deleteHomework, pageTeacherHomeworks, pageTeacherClasses, publishHomework, updateHomework,
} from '@/api/teacher'
import { uploadFile } from '@/api/file'
import { cleanParams, HW_STATUS, isOverdue, shortTime } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const classes = ref([])
const query = reactive({ teachingClassId: null, status: null, keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await pageTeacherHomeworks(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { Object.assign(query, { teachingClassId: null, status: null, keyword: '', page: 1 }); load() }

// ---------- 新建 / 编辑 ----------
const dialogVisible = ref(false)
const saving = ref(false)
const editingRow = ref(null)
const formRef = ref()
const uploading = ref(false)
const form = reactive({
  teachingClassId: null, title: '', content: '', totalScore: 100, deadline: '', allowLate: 0,
  attachmentName: '', attachmentUrl: '',
})
const rules = {
  teachingClassId: [{ required: true, message: '请选择教学班', trigger: 'change' }],
  title: [{ required: true, message: '请输入作业标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入作业要求', trigger: 'blur' }],
  totalScore: [{ required: true, message: '请输入总分', trigger: 'blur' }],
  deadline: [{ required: true, message: '请选择截止时间', trigger: 'change' }],
}
const ACCEPT = '.zip,.rar,.7z,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.java,.py,.c,.cpp,.jpg,.jpeg,.png'
const isPublishedEdit = ref(false)

function openCreate() {
  editingRow.value = null
  isPublishedEdit.value = false
  Object.assign(form, {
    teachingClassId: query.teachingClassId || classes.value[0]?.id || null, title: '', content: '',
    totalScore: 100, deadline: '', allowLate: 0, attachmentName: '', attachmentUrl: '',
  })
  dialogVisible.value = true
  setTimeout(() => formRef.value?.clearValidate?.(), 0)
}
function openEdit(row) {
  editingRow.value = row
  isPublishedEdit.value = row.status === 1
  Object.assign(form, {
    teachingClassId: row.teachingClassId, title: row.title, content: row.content || '',
    totalScore: row.totalScore, deadline: row.deadline, allowLate: row.allowLate ?? 0,
    attachmentName: row.attachmentName || '', attachmentUrl: row.attachmentUrl || '',
  })
  dialogVisible.value = true
  setTimeout(() => formRef.value?.clearValidate?.(), 0)
}

async function doUpload(options) {
  uploading.value = true
  try {
    const res = await uploadFile(options.file)
    form.attachmentName = res.fileName
    form.attachmentUrl = res.fileUrl
    ElMessage.success('附件上传成功')
    options.onSuccess?.(res)
  } catch (e) {
    options.onError?.(e)
  } finally {
    uploading.value = false
  }
}
function clearAttachment() {
  form.attachmentName = ''
  form.attachmentUrl = ''
}

async function submit() {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { return }
  if (form.deadline && new Date(form.deadline.replace(' ', 'T')) <= new Date() && !form.allowLate) {
    ElMessage.warning('截止时间早于当前时间，且未允许迟交，学生将无法提交')
  }
  saving.value = true
  try {
    const payload = { ...form }
    if (editingRow.value) {
      await updateHomework(editingRow.value.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createHomework(payload)
      ElMessage.success('已保存为草稿，发布后学生才可见')
    }
    dialogVisible.value = false
    load()
  } catch { /* 拦截器已提示 */ } finally { saving.value = false }
}

async function publish(row) {
  try {
    await ElMessageBox.confirm(`发布后所有选课学生即可看到并提交「${row.title}」，确定发布吗？`, '发布确认', { type: 'info', confirmButtonText: '发布', cancelButtonText: '取消' })
  } catch { return }
  try {
    await publishHomework(row.id)
    ElMessage.success('发布成功')
    load()
  } catch { /* ignore */ }
}
async function remove(row) {
  const tip = row.status === 1
    ? `「${row.title}」已发布，删除将同时清除学生提交记录，且不可恢复，确定删除吗？`
    : `确定删除草稿「${row.title}」吗？`
  try {
    await ElMessageBox.confirm(tip, '删除确认', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await deleteHomework(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && query.page > 1) query.page--
    load()
  } catch { /* ignore */ }
}

onMounted(async () => {
  try {
    const data = await pageTeacherClasses({ page: 1, size: 50 })
    classes.value = data.list
  } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>作业管理</h2>
        <p class="sub">新建作业默认保存为草稿，发布后学生才可见；作业分 100 分制</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新建作业</el-button>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.teachingClassId" placeholder="全部教学班" clearable filterable style="width: 220px" @change="search">
          <el-option v-for="c in classes" :key="c.id" :label="c.teachingClassName" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 120px" @change="search">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索作业标题" clearable style="width: 200px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="作业标题" min-width="200">
          <template #default="{ row }">
            <div style="font-weight: 600">{{ row.title }}</div>
            <div class="muted" style="font-size: 12px">{{ row.courseName }} · {{ row.teachingClassName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="170">
          <template #default="{ row }">
            <div>{{ shortTime(row.deadline) }}</div>
            <el-tag v-if="row.status === 1 && isOverdue(row.deadline)" size="small" type="info" effect="plain">已截止</el-tag>
            <el-tag v-else-if="row.status === 1" size="small" type="success" effect="plain">进行中</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="HW_STATUS[row.status]?.type" size="small" effect="plain">{{ HW_STATUS[row.status]?.text || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="已交 / 应交" width="104">
          <template #default="{ row }">
            <template v-if="row.status === 1">{{ row.submittedCount }} / {{ row.totalCount }}</template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="待批改" width="80">
          <template #default="{ row }">
            <template v-if="row.status === 1">
              <b v-if="row.pendingCount > 0" style="color: #e6a23c">{{ row.pendingCount }}</b>
              <span v-else class="muted">0</span>
            </template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 1">
              <el-button link type="primary" @click="router.push(`/teacher/homeworks/${row.id}/submissions`)">批改</el-button>
              <el-button link type="primary" @click="router.push(`/teacher/homeworks/${row.id}/statistics`)">统计</el-button>
            </template>
            <template v-else>
              <el-button link type="success" @click="publish(row)">发布</el-button>
            </template>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无作业，点击右上角新建" :image-size="80" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingRow ? (isPublishedEdit ? '编辑已发布作业' : '编辑作业草稿') : '新建作业'" width="640px" destroy-on-close>
      <el-alert v-if="isPublishedEdit" type="info" :closable="false" show-icon style="margin-bottom: 14px"
                title="已发布作业仅可修改作业要求、截止时间、是否允许迟交和附件；标题与总分不可修改。已截止后将不允许再延长截止时间或改为允许迟交。" />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="教学班" prop="teachingClassId">
          <el-select v-model="form.teachingClassId" placeholder="请选择教学班" filterable style="width: 100%" :disabled="!!editingRow">
            <el-option v-for="c in classes" :key="c.id" :label="`${c.teachingClassName}（${c.courseName}）`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="作业标题" prop="title">
          <el-input v-model="form.title" maxlength="150" show-word-limit placeholder="如 第一次作业：线性表" :disabled="isPublishedEdit" />
        </el-form-item>
        <el-form-item label="作业要求" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="5" maxlength="5000" show-word-limit placeholder="请填写作业内容与提交要求" />
        </el-form-item>
        <el-form-item label="总分" prop="totalScore">
          <el-input-number v-model="form.totalScore" :min="1" :max="100" :step="10" :disabled="isPublishedEdit" />
          <span class="muted" style="margin-left: 8px">分（满分 100）</span>
        </el-form-item>
        <el-form-item label="截止时间" prop="deadline">
          <el-date-picker v-model="form.deadline" type="datetime" placeholder="选择截止时间" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="允许迟交">
          <el-switch v-model="form.allowLate" :active-value="1" :inactive-value="0" />
          <span class="muted" style="margin-left: 10px">{{ form.allowLate ? '截止后仍可提交，提交会标记为“迟交”' : '截止后学生无法提交' }}</span>
        </el-form-item>
        <el-form-item label="作业附件">
          <div v-if="form.attachmentUrl" class="attached-file">
            <el-icon><Paperclip /></el-icon>
            <a :href="form.attachmentUrl" target="_blank" class="link">{{ form.attachmentName }}</a>
            <el-button link type="danger" size="small" @click="clearAttachment">移除</el-button>
          </div>
          <el-upload v-else :show-file-list="false" :http-request="doUpload" :accept="ACCEPT" :disabled="uploading">
            <el-button :icon="Upload" :loading="uploading">{{ uploading ? '上传中…' : '上传附件' }}</el-button>
          </el-upload>
          <div class="form-tip">选填，支持 zip/rar/7z/pdf/office/文本/代码/图片等，单个不超过 20MB</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.attached-file {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 0 10px;
  height: 32px;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  background: #f8fafc;
  max-width: 100%;
}
.attached-file a {
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>