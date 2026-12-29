<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Refresh, Search } from '@element-plus/icons-vue'
import { pageStudentClasses, pageStudentHomeworks } from '@/api/student'
import { cleanParams, MY_STATUS, remainText, shortTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const classes = ref([])
const query = reactive({
  teachingClassId: route.query.teachingClassId ? Number(route.query.teachingClassId) : null,
  status: '', page: 1, size: 10,
})

async function load() {
  loading.value = true
  try {
    const data = await pageStudentHomeworks(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { Object.assign(query, { teachingClassId: null, status: '', page: 1 }); load() }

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
        <h2>我的作业</h2>
        <p class="sub">查看各课程发布的作业，截止前提交；已退回的作业可修改后重新提交</p>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.teachingClassId" placeholder="全部课程" clearable filterable style="width: 220px" @change="search">
          <el-option v-for="c in classes" :key="c.id" :label="`${c.courseName}（${c.teachingClassName}）`" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 150px" @change="search">
          <el-option label="待提交" value="TODO" />
          <el-option label="待批改" value="SUBMITTED" />
          <el-option label="已批改" value="GRADED" />
          <el-option label="已退回" value="RETURNED" />
          <el-option label="已截止未交" value="OVERDUE" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="作业" min-width="220">
          <template #default="{ row }">
            <div class="link" style="font-weight: 600" @click="router.push(`/student/homeworks/${row.homeworkId}`)">{{ row.title }}</div>
            <div class="muted" style="font-size: 12px">{{ row.courseName }} · {{ row.teachingClassName }} · {{ row.teacherName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="164">
          <template #default="{ row }">
            <div>{{ shortTime(row.deadline) }}</div>
            <div class="muted" style="font-size: 12px">
              {{ row.myStatus === 'TODO' || row.myStatus === 'RETURNED' ? remainText(row.deadline) : `总分 ${row.totalScore}` }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="我的状态" width="106">
          <template #default="{ row }">
            <el-tag :type="MY_STATUS[row.myStatus]?.type || 'info'" size="small" effect="plain">{{ MY_STATUS[row.myStatus]?.text || row.myStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="得分" width="92">
          <template #default="{ row }">
            <template v-if="row.myStatus === 'GRADED' && row.score != null">
              <b style="color: #2f6bff">{{ row.score }}</b><span class="muted"> / {{ row.totalScore }}</span>
            </template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="104" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.canSubmit" link type="primary" @click="router.push(`/student/homeworks/${row.homeworkId}`)">
              {{ row.myStatus === 'RETURNED' ? '重新提交' : '去提交' }}
            </el-button>
            <el-button v-else link type="primary" @click="router.push(`/student/homeworks/${row.homeworkId}`)">查看详情</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无符合条件的作业" :image-size="80" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>
  </div>
</template>