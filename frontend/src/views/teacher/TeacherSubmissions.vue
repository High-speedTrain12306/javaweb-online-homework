<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Refresh, Search } from '@element-plus/icons-vue'
import { getHomeworkSubmissions, getTeacherHomework } from '@/api/teacher'
import { cleanParams, shortTime, SUB_CODE } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const homeworkId = Number(route.params.id)

const hw = ref(null)
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ status: '', late: null, keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await getHomeworkSubmissions(homeworkId, cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { Object.assign(query, { status: '', late: null, keyword: '', page: 1 }); load() }
function refreshAll() {
  load()
  getTeacherHomework(homeworkId).then((d) => { hw.value = d }).catch(() => {})
}
function quickFilter(status) { query.status = status; search() }
function goDetail(row) {
  if (row.submissionId == null) return
  router.push(`/teacher/submissions/${row.submissionId}`)
}

onMounted(async () => {
  try { hw.value = await getTeacherHomework(homeworkId) } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="router.push('/teacher/homeworks')">返回作业管理</el-button>
        <h2 style="margin-top: 6px">{{ hw?.title || '提交列表' }}</h2>
        <p class="sub" v-if="hw">{{ hw.courseName }} · {{ hw.teachingClassName }} · 截止 {{ shortTime(hw.deadline) }} · 总分 {{ hw.totalScore }}</p>
      </div>
      <div class="actions">
        <el-button @click="router.push(`/teacher/homeworks/${homeworkId}/statistics`)">查看统计</el-button>
      </div>
    </div>

    <div class="stat-grid" v-if="hw">
      <div class="stat-card stat-click" @click="quickFilter('')">
        <div><div class="stat-val">{{ hw.totalCount }}</div><div class="stat-label">应交</div></div>
      </div>
      <div class="stat-card stat-click" @click="quickFilter('PENDING')">
        <div><div class="stat-val" style="color: #2f6bff">{{ hw.submittedCount }}</div><div class="stat-label">已交</div></div>
      </div>
      <div class="stat-card stat-click" @click="quickFilter('UNSUBMITTED')">
        <div><div class="stat-val" style="color: #94a3b8">{{ hw.unsubmittedCount }}</div><div class="stat-label">未交</div></div>
      </div>
      <div class="stat-card stat-click" @click="quickFilter('PENDING')">
        <div><div class="stat-val" style="color: #e6a23c">{{ hw.pendingCount }}</div><div class="stat-label">待批改</div></div>
      </div>
      <div class="stat-card stat-click" @click="quickFilter('GRADED')">
        <div><div class="stat-val" style="color: #10b981">{{ hw.gradedCount }}</div><div class="stat-label">已批改</div></div>
      </div>
      <div class="stat-card stat-click" @click="quickFilter('RETURNED')">
        <div><div class="stat-val" style="color: #ef4444">{{ hw.returnedCount }}</div><div class="stat-label">已退回</div></div>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="search">
          <el-option label="未提交" value="UNSUBMITTED" />
          <el-option label="待批改" value="PENDING" />
          <el-option label="已批改" value="GRADED" />
          <el-option label="已退回" value="RETURNED" />
        </el-select>
        <el-select v-model="query.late" placeholder="是否迟交" clearable style="width: 120px" @change="search">
          <el-option label="正常提交" :value="0" />
          <el-option label="迟交" :value="1" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索学号 / 姓名" clearable style="width: 200px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="studentNo" label="学号" width="112" />
        <el-table-column prop="realName" label="姓名" width="90" />
        <el-table-column prop="className" label="行政班" width="104" class-name="hide-sm" />
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="SUB_CODE[row.statusCode]?.type || 'info'" size="small" effect="plain">{{ SUB_CODE[row.statusCode]?.text || row.statusCode }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="164">
          <template #default="{ row }">{{ row.submitTime ? shortTime(row.submitTime) : '—' }}</template>
        </el-table-column>
        <el-table-column label="迟交" width="70">
          <template #default="{ row }">
            <el-tag v-if="row.isLate === 1" size="small" type="warning">迟交</el-tag>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="得分" width="96">
          <template #default="{ row }">
            <b v-if="row.statusCode === 'GRADED' && row.score != null" style="color: #2f6bff">{{ row.score }}</b>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.statusCode === 'UNSUBMITTED'" link disabled>未提交</el-button>
            <el-button v-else link type="primary" @click="goDetail(row)">{{ row.statusCode === 'GRADED' ? '查看' : '批改' }}</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="没有符合条件的记录" :image-size="80" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.stat-click {
  cursor: pointer;
  transition: box-shadow 0.15s, transform 0.15s;
}
.stat-click:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.08);
}
</style>