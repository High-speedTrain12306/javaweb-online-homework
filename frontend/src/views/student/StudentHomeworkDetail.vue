<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Download, Paperclip, Upload } from '@element-plus/icons-vue'
import { getStudentHomework, submitHomework } from '@/api/student'
import { uploadFile } from '@/api/file'
import { formatSize, isOverdue, MY_STATUS, remainText, shortTime, SUB_CODE } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const homeworkId = Number(route.params.id)

const loading = ref(true)
const detail = ref(null)
const submitting = ref(false)
const uploading = ref(false)
const uploadingCount = ref(0)
const form = reactive({ content: '', files: [] })
const ACCEPT = '.zip,.rar,.7z,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.java,.py,.c,.cpp,.jpg,.jpeg,.png'

async function load() {
  loading.value = true
  try {
    const d = await getStudentHomework(homeworkId)
    detail.value = d
    if (d.canSubmit) {
      form.content = d.submission?.content || ''
      form.files = (d.submission?.files || []).map((f) => ({
        fileName: f.fileName, fileUrl: f.fileUrl, fileSize: f.fileSize, fileType: f.fileType,
      }))
    }
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}

const statusText = computed(() => MY_STATUS[detail.value?.myStatus]?.text || '')
const sub = computed(() => detail.value?.submission || null)

async function doUpload(options) {
  uploadingCount.value++
  uploading.value = true
  try {
    const res = await uploadFile(options.file)
    form.files.push({ fileName: res.fileName, fileUrl: res.fileUrl, fileSize: res.fileSize, fileType: res.fileType })
    ElMessage.success(`「${res.fileName}」上传成功`)
    options.onSuccess?.(res)
  } catch (e) {
    options.onError?.(e)
  } finally {
    uploadingCount.value--
    uploading.value = uploadingCount.value > 0
  }
}
function removeFile(idx) {
  form.files.splice(idx, 1)
}

async function submit() {
  if (!form.content.trim() && !form.files.length) {
    ElMessage.warning('请填写作业内容或上传附件，至少提交一项')
    return
  }
  if (sub.value && detail.value.myStatus !== 'RETURNED') {
    try {
      await ElMessageBox.confirm('你已提交过本次作业，重新提交将覆盖之前的提交内容，确定继续吗？', '重新提交确认', { type: 'warning', confirmButtonText: '覆盖提交', cancelButtonText: '取消' })
    } catch { return }
  }
  submitting.value = true
  try {
    await submitHomework(homeworkId, { content: form.content, files: form.files })
    ElMessage.success('提交成功，等待教师批改')
    await load()
  } catch { /* 拦截器已提示 */ } finally { submitting.value = false }
}

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="router.push('/student/homeworks')">返回我的作业</el-button>
        <h2 style="margin-top: 6px">{{ detail?.title || '作业详情' }}</h2>
        <p class="sub" v-if="detail">{{ detail.courseName }} · {{ detail.teachingClassName }} · {{ detail.teacherName }} · 总分 {{ detail.totalScore }}</p>
      </div>
      <div class="actions" v-if="detail">
        <el-tag :type="MY_STATUS[detail.myStatus]?.type || 'info'" effect="dark">{{ statusText }}</el-tag>
      </div>
    </div>

    <template v-if="detail">
      <el-row :gutter="16">
        <el-col :xs="24" :lg="15">
          <el-card class="panel-card" shadow="never">
            <template #header>
              <div class="card-head">
                <span>作业要求</span>
                <span class="muted" style="font-weight: normal; font-size: 13px">
                  截止 {{ shortTime(detail.deadline) }} · {{ remainText(detail.deadline) }}
                  <el-tag v-if="detail.allowLate" size="small" type="warning" effect="plain" style="margin-left: 6px">允许迟交</el-tag>
                </span>
              </div>
            </template>
            <div class="content-box">{{ detail.content }}</div>
            <div v-if="detail.attachmentUrl" class="file-row" style="margin-top: 12px">
              <el-icon><Paperclip /></el-icon>
              <span class="file-name">{{ detail.attachmentName || '作业附件' }}</span>
              <a :href="detail.attachmentUrl" target="_blank" download class="link file-dl"><el-icon><Download /></el-icon> 下载附件</a>
            </div>
          </el-card>

          <el-card class="panel-card" shadow="never">
            <template #header>
              <div class="card-head">
                <span>{{ detail.canSubmit ? (detail.myStatus === 'RETURNED' ? '重新提交作业' : '提交作业') : '我的提交' }}</span>
                <span v-if="sub" class="muted" style="font-weight: normal; font-size: 13px">
                  提交时间 {{ shortTime(sub.submitTime) }}
                  <el-tag v-if="sub.isLate === 1" size="small" type="warning" effect="plain" style="margin-left: 6px">迟交</el-tag>
                </span>
              </div>
            </template>

            <template v-if="detail.canSubmit">
              <el-alert v-if="detail.myStatus === 'RETURNED'" type="error" :closable="false" show-icon style="margin-bottom: 12px"
                        :title="`作业已被退回，请修改后重新提交${sub?.comment ? '：' + sub.comment : ''}`" />
              <el-alert v-else-if="sub" type="info" :closable="false" show-icon style="margin-bottom: 12px"
                        title="你已提交过本次作业，如需修改可在截止前重新提交（将覆盖原提交）" />
              <el-form label-position="top">
                <el-form-item label="作业内容">
                  <el-input v-model="form.content" type="textarea" :rows="7" maxlength="5000" show-word-limit placeholder="在此填写作业的文字内容、思路或说明…" />
                </el-form-item>
                <el-form-item label="附件">
                  <div style="width: 100%">
                    <div v-for="(f, i) in form.files" :key="i" class="file-row" style="margin-bottom: 8px">
                      <el-icon><Paperclip /></el-icon>
                      <span class="file-name">{{ f.fileName }}</span>
                      <span class="muted">{{ formatSize(f.fileSize) }}</span>
                      <el-button link type="danger" @click="removeFile(i)">移除</el-button>
                    </div>
                    <el-upload :show-file-list="false" :http-request="doUpload" :accept="ACCEPT" multiple :disabled="uploading">
                      <el-button :icon="Upload" :loading="uploading">{{ uploading ? '上传中…' : '添加附件' }}</el-button>
                    </el-upload>
                    <div class="form-tip">支持 zip/rar/7z/pdf/office/文本/代码/图片等，单个不超过 20MB；可上传多个</div>
                  </div>
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="submitting" @click="submit">
                    {{ detail.myStatus === 'RETURNED' ? '重新提交' : '提交作业' }}
                  </el-button>
                </el-form-item>
              </el-form>
            </template>

            <template v-else>
              <template v-if="sub">
                <div class="content-box" v-if="sub.content">{{ sub.content }}</div>
                <div v-else class="muted">（未填写文字内容）</div>
                <div v-if="sub.files && sub.files.length" style="margin-top: 12px">
                  <div class="muted" style="margin-bottom: 8px">提交附件（{{ sub.files.length }} 个）</div>
                  <div v-for="f in sub.files" :key="f.id" class="file-row">
                    <el-icon><Paperclip /></el-icon>
                    <span class="file-name">{{ f.fileName }}</span>
                    <span class="muted">{{ formatSize(f.fileSize) }}</span>
                    <a :href="f.fileUrl" target="_blank" download class="link file-dl"><el-icon><Download /></el-icon> 下载</a>
                  </div>
                </div>
                <div class="muted" style="margin-top: 12px; font-size: 13px">
                  已过截止时间，不能再提交或修改。
                </div>
              </template>
              <el-empty v-else description="该作业已截止，你未提交" :image-size="70" />
            </template>
          </el-card>
        </el-col>

        <el-col :xs="24" :lg="9">
          <el-card class="panel-card" shadow="never">
            <template #header>批改结果</template>

            <div v-if="!sub" class="result-empty">
              <el-empty :description="detail.myStatus === 'OVERDUE' ? '已截止且未提交' : '尚未提交，请在截止前完成'" :image-size="70" />
            </div>

            <div v-else-if="sub.statusCode === 'PENDING'" class="result-box pending">
              <el-tag type="warning" size="small" effect="plain">待批改</el-tag>
              <p style="margin: 10px 0 0">已于 {{ shortTime(sub.submitTime) }} 提交，教师尚未批改，请耐心等待。</p>
            </div>

            <div v-else-if="sub.statusCode === 'GRADED'" class="result-box graded">
              <div class="big-score">
                <b>{{ sub.score }}</b><span>/ {{ detail.totalScore }}</span>
              </div>
              <div class="muted" style="font-size: 13px">批改时间：{{ shortTime(sub.gradedTime) }}</div>
              <div class="comment-block" v-if="sub.comment">
                <div class="muted" style="font-size: 12px; margin-bottom: 4px">教师评语</div>
                <div style="white-space: pre-wrap">{{ sub.comment }}</div>
              </div>
              <div v-else class="muted" style="margin-top: 10px; font-size: 13px">教师未填写评语</div>
            </div>

            <div v-else-if="sub.statusCode === 'RETURNED'" class="result-box returned">
              <el-tag type="danger" size="small" effect="plain">已退回</el-tag>
              <div class="comment-block" style="margin-top: 10px">
                <div class="muted" style="font-size: 12px; margin-bottom: 4px">退回原因</div>
                <div style="white-space: pre-wrap">{{ sub.comment || '（未填写）' }}</div>
              </div>
              <p class="muted" style="margin: 10px 0 0; font-size: 13px">
                {{ detail.canSubmit ? '请在左侧修改后重新提交。' : '作业已截止，无法重新提交。' }}
              </p>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<style scoped>
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}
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
  gap: 10px;
  padding: 8px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  flex-wrap: wrap;
}
.file-name {
  flex: 1;
  min-width: 140px;
  word-break: break-all;
  font-weight: 500;
}
.file-dl {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  text-decoration: none;
}
.result-box {
  border-radius: 10px;
  padding: 14px;
}
.result-box.pending {
  background: #fffbeb;
}
.result-box.graded {
  background: #f0fdf4;
}
.result-box.returned {
  background: #fef2f2;
}
.big-score {
  display: flex;
  align-items: baseline;
  gap: 6px;
  color: #059669;
  margin-bottom: 4px;
}
.big-score b {
  font-size: 40px;
  line-height: 1;
}
.big-score span {
  font-size: 15px;
  opacity: 0.8;
}
.comment-block {
  margin-top: 12px;
  background: rgba(255, 255, 255, 0.75);
  border-radius: 8px;
  padding: 10px 12px;
  line-height: 1.7;
  word-break: break-word;
}
</style>