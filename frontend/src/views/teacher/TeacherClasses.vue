<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, Search } from '@element-plus/icons-vue'
import { pageTeacherClasses } from '@/api/teacher'
import { getSemesters } from '@/api/common'
import { CLASS_STATUS, cleanParams } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const semesters = ref([])
const query = reactive({ semester: '', keyword: '', page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const data = await pageTeacherClasses(cleanParams(query))
    list.value = data.list
    total.value = data.total
  } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}
function search() { query.page = 1; load() }
function reset() { query.semester = ''; query.keyword = ''; query.page = 1; load() }

onMounted(async () => {
  try { semesters.value = await getSemesters() } catch { /* ignore */ }
  load()
})
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>我的教学班</h2>
        <p class="sub">仅显示当前教师任教的教学班，可查看学生名单与成绩汇总</p>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="toolbar">
        <el-select v-model="query.semester" placeholder="全部学期" clearable style="width: 160px" @change="search">
          <el-option v-for="s in semesters" :key="s" :label="s" :value="s" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="搜索教学班 / 课程" clearable style="width: 220px" @keyup.enter="search" @clear="search" />
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="classCode" label="教学班编号" width="160" />
        <el-table-column label="教学班名称" min-width="190">
          <template #default="{ row }">
            <span class="link" @click="router.push(`/teacher/classes/${row.id}`)">{{ row.teachingClassName }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" width="130" />
        <el-table-column prop="semester" label="学期" width="120" class-name="hide-sm" />
        <el-table-column label="选课 / 容量" width="100">
          <template #default="{ row }">{{ row.selectedCount }} / {{ row.capacity }}</template>
        </el-table-column>
        <el-table-column prop="homeworkCount" label="作业数" width="84" />
        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="CLASS_STATUS[row.status]?.type" size="small" effect="plain">{{ CLASS_STATUS[row.status]?.text || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/teacher/classes/${row.id}`)">学生名单</el-button>
            <el-button link type="primary" @click="router.push({ path: `/teacher/classes/${row.id}`, query: { tab: 'grades' } })">成绩汇总</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无任教教学班" :image-size="80" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @change="load" />
      </div>
    </el-card>
  </div>
</template>