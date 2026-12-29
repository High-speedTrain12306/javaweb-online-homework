<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Check, Download, RefreshLeft } from '@element-plus/icons-vue'
import { getSubmissionDetail, gradeSubmission } from '@/api/teacher'
import { formatSize, shortTime, SUB_CODE } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const submissionId = Number(route.params.id)

const loading = ref(true)
const detail = ref(null)
const grading = ref(false)
const gradeForm = reactive({ score: null, comment: '' })
function backToList() {
  if (detail.value?.homeworkId) router.push(`/teacher/homeworks/${detail.value.homeworkId}/submissions`)
  else router.back()
}

async function load() {
  loading.value = true
  try {
    const d = await getSubmissionDetail(submissionId)
    detail.value = d
    gradeForm.score = d.score != null ? Number(d.score) : null
    gradeForm.comment = d.comment || ''
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}

async function doGrade() {
  if (gradeForm.score == null || gradeForm.score === '') {
    ElMessage.warning('请填写得分')
    return
  }
  const total = detail.value.homework.totalScore
  if (gradeForm.score < 0 || gradeForm.score > total) {
    ElMessage.warning(`得分必须在 0 ~ ${total} 之间`)
    return
  }
  grading.value = true
  try {
    await gradeSubmission(submissionId, { action: 'GRADE', score: gradeForm.score, comment: gradeForm.comment?.trim() || '' })
    ElMessage.success('批改成功')
    load()
  } catch { /* 拦截器已提示 */ } finally { grading.value = false }
}

async function doReturn() {
  if (!gradeForm.comment || !gradeForm.comment.trim()) {
    ElMessage.warning('退回时必须填写退回原因')
    return
  }
  try {
    await ElMessageBox.confirm('退回后该学生需重新编辑并再次提交，确定退回吗？', '退回确认', { type: 'warning', confirmButtonText: '退回', cancelButtonText: '取消' })
  } catch { return }
  grading.value = true
  try {
    await gradeSubmission(submissionId, { action: 'RETURN', comment: gradeForm.comment.trim() })
    ElMessage.success('已退回')
    load()
  } catch { /* ignore */ } finally { grading.value = false }
}

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="backToList">返回提交列表</el-button>
        <h2 style="margin-top: 6px">提交详情 · {{ detail?.student?.realName || '' }}</h2>
        <p class="sub" v-if="detail">{{ detail.homework.title }} · {{ detail.homework.courseName }} · {{ detail.homework.teachingClassName }}</p>
      </div>
      <div class="actions" v-if="detail">
        <el-tag :type="SUB_CODE[detail.statusCode]?.type" effect="dark">{{ SUB_CODE[detail.statusCode]?.text }}</el-tag>
      </div>
    </div>

    <template v-if="detail">
      <el-card class="panel-card" shadow="never">
        <template #header>学生与作业信息</template>
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="学号">{{ detail.student.studentNo }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ detail.student.realName }}</el-descriptions-item>
          <el-descriptions-item label="行政班">{{ detail.student.className || '—' }}</el-descriptions-item>
          <el-descriptions-item label="学院">{{ detail.student.collegeName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="专业">{{ detail.student.majorName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">
            {{ shortTime(detail.submitTime) }}
            <el-tag v-if="detail.isLate === 1" size="small" type="warning" effect="plain" style="margin-left: 6px">迟交</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="作业总分">{{ detail.homework.totalScore }} 分</el-descriptions-item>
          <el-descriptions-item label="作业截止时间">{{ shortTime(detail.homework.deadline) }}</el-descriptions-item>
          <el-descriptions-item label="是否允许迟交">{{ detail.homework.allowLate ? '允许' : '不允许' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card class="panel-card" shadow="never">
        <template #header>作业要求</template>
        <div class="content-box">{{ detail.homework.content }}</div>
      </el-card>

      <el-card class="panel-card" shadow="never">
        <template #header>学生提交内容</template>
        <div class="content-box" v-if="detail.content">{{ detail.content }}</div>
        <div class="muted" v-else>（学生未填写文字内容）</div>

        <div style="margin-top: 16px" v-if="detail.files && detail.files.length">
          <div class="muted" style="margin-bottom: 8px">提交附件（{{ detail.files.length }} 个）</div>
          <div v-for="f in detail.files" :key="f.id" class="file-row">
            <span class="file-name">{{ f.fileName }}</span>
            <span class="muted">{{ formatSize(f.fileSize) }}</span>
            <a :href="f.fileUrl" target="_blank" download class="link file-dl"><el-icon><Download /></el-icon> 下载</a>
          </div>
        </div>
      </el-card>

      <el-card class="panel-card" shadow="never">
        <template #header>
          <div class="grade-head">
            <span>批改</span>
            <span v-if="detail.gradedTime" class="muted" style="font-weight: normal; font-size: 13px">最近批改时间：{{ shortTime(detail.gradedTime) }}</span>
          </div>
        </template>

        <div v-if="detail.status === 2" style="margin-bottom: 12px">
          <el-alert type="success" :closable="false" show-icon
                    :title="`已批改：${detail.score} / ${detail.homework.totalScore} 分`"
                    :description="detail.comment ? `评语：${detail.comment}` : '未填写评语'" />
        </div>
        <div v-else-if="detail.status === 3" style="margin-bottom: 12px">
          <el-alert type="error" :closable="false" show-icon title="已退回，等待学生重新提交"
                    :description="detail.comment ? `退回原因：${detail.comment}` : ''" />
        </div>

        <el-form label-width="76px" style="max-width: 640px">
          <el-form-item label="得分">
            <el-input-number v-model="gradeForm.score" :min="0" :max="detail.homework.totalScore" :step="0.5" :precision="1" placeholder="0 ~ 满分" />
            <span class="muted" style="margin-left: 10px">/ {{ detail.homework.totalScore }} 分（最多一位小数）</span>
          </el-form-item>
          <el-form-item label="评语">
            <el-input v-model="gradeForm.comment" type="textarea" :rows="3" maxlength="500" show-word-limit
                      :placeholder="detail.status === 3 ? '重新批改可选填评语；重新退回必填退回原因' : '选填；退回时必填退回原因'" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Check" :loading="grading" @click="doGrade">{{ detail.status === 2 ? '重新批改' : '保存批改' }}</el-button>
            <el-button type="danger" plain :icon="RefreshLeft" :loading="grading" @click="doReturn">退回重做</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </template>
  </div>
</template>

<style scoped>
.content-box {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.75;
  color: #1e293b;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px 14px;
  min-height: 48px;
}
.file-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}
.file-name {
  flex: 1;
  min-width: 160px;
  word-break: break-all;
  font-weight: 500;
}
.file-dl {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  text-decoration: none;
}
.grade-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
</style>