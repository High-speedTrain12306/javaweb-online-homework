<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Refresh, Search } from '@element-plus/icons-vue'
import { pageStudentClasses, pageStudentScores } from '@/api/student'
import { cleanParams, shortTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const classes = ref([])
const query = reactive({
  teachingClassId: route.query.teachingClassId ? Number(route.query.teachingClassId) : null,
  page: 1, size: 10,
})

async function load() {
  loading.value = true
  try {
    const data = await pageStudentScores(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { query.teachingClassId = null; query.page = 1; load() }

const gradedRows = computed(() => list.value.filter((r) => r.statusCode === 'GRADED' && r.score != null))
const avgRate = computed(() => {
  if (!gradedRows.value.length) return null
  const sum = gradedRows.value.reduce((acc, r) => acc + Number(r.score) / Number(r.totalScore), 0)
  return ((sum / gradedRows.value.length) * 100).toFixed(1)
})

function statusTag(r) {
  if (r.statusCode === 'GRADED') return { text: '已批改', type: 'success' }
  if (r.statusCode === 'RETURNED') return { text: '已退回', type: 'danger' }
  return { text: r.statusText || '—', type: 'info' }
}

onMounted(async () => {
  try {
    const data = await pageStudentClasses({ page: 1, size: 50 })
    classes.value = data.list
  } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>我的成绩</h2>
        <p class="sub">仅显示教师已批改或已退回的作业记录；待批改的作业在提交后由教师处理</p>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div><div class="stat-val">{{ total }}</div><div class="stat-label">成绩记录数</div></div>
      </div>
      <div class="stat-card">
        <div><div class="stat-val" style="color: #10b981">{{ gradedRows.length }}</div><div class="stat-label">本页已批改</div></div>
      </div>
      <div class="stat-card">
        <div><div class="stat-val" style="color: #2f6bff">{{ avgRate != null ? avgRate + '%' : '—' }}</div><div class="stat-label">本页平均得分率</div></div>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.teachingClassId" placeholder="全部课程" clearable filterable style="width: 240px" @change="search">
          <el-option v-for="c in classes" :key="c.id" :label="`${c.courseName}（${c.teachingClassName}）`" :value="c.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="作业" min-width="200">
          <template #default="{ row }">
            <div class="link" style="font-weight: 600" @click="router.push(`/student/homeworks/${row.homeworkId}`)">{{ row.title }}</div>
            <div class="muted" style="font-size: 12px">{{ row.courseName }} · {{ row.teachingClassName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="statusTag(row).type" size="small" effect="plain">{{ statusTag(row).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="得分" width="100">
          <template #default="{ row }">
            <template v-if="row.statusCode === 'GRADED' && row.score != null">
              <b style="color: #2f6bff; font-size: 16px">{{ row.score }}</b><span class="muted"> / {{ row.totalScore }}</span>
            </template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="150" class-name="hide-sm">
          <template #default="{ row }">
            {{ shortTime(row.submitTime) }}
            <el-tag v-if="row.isLate === 1" size="small" type="warning" effect="plain">迟交</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="批改时间" width="150" class-name="hide-sm">
          <template #default="{ row }">{{ shortTime(row.gradedTime) }}</template>
        </el-table-column>
        <el-table-column label="教师评语 / 退回原因" min-width="180">
          <template #default="{ row }">
            <span v-if="row.comment" :title="row.comment" style="display: inline-block; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; vertical-align: bottom">{{ row.comment }}</span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无成绩记录" :image-size="80" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>
  </div>
</template>