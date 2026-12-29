<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Refresh } from '@element-plus/icons-vue'
import { getHomeworkStatistics } from '@/api/teacher'
import EChart from '@/components/EChart.vue'
import { shortTime, SUB_CODE } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const homeworkId = Number(route.params.id)

const loading = ref(true)
const data = ref(null)

async function load() {
  loading.value = true
  try { data.value = await getHomeworkStatistics(homeworkId) } catch { /* 拦截器已提示 */ } finally { loading.value = false }
}

const scoreOption = computed(() => {
  const ranges = data.value?.scoreRanges || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 40, right: 20, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: ranges.map((r) => r.label), axisTick: { alignWithLabel: true } },
    yAxis: { type: 'value', minInterval: 1, name: '人数' },
    series: [{
      name: '人数',
      type: 'bar',
      barWidth: '46%',
      data: ranges.map((r) => r.count),
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: '#5aa8ff' }, { offset: 1, color: '#2f6bff' }],
        },
      },
      label: { show: true, position: 'top' },
    }],
  }
})

const statusOption = computed(() => {
  const d = data.value
  const items = [
    { name: '已批改', value: d?.gradedCount || 0, itemStyle: { color: '#10b981' } },
    { name: '待批改', value: d?.pendingCount || 0, itemStyle: { color: '#f59e0b' } },
    { name: '已退回', value: d?.returnedCount || 0, itemStyle: { color: '#ef4444' } },
    { name: '未提交', value: d?.unsubmittedCount || 0, itemStyle: { color: '#94a3b8' } },
  ]
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 人（{d}%）' },
    legend: { bottom: 0 },
    series: [{
      name: '批改状态',
      type: 'pie',
      radius: ['42%', '66%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { formatter: '{b}\n{c} 人' },
      data: items.filter((i) => i.value > 0),
    }],
  }
})

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <el-button text :icon="ArrowLeft" @click="router.push('/teacher/homeworks')">返回作业管理</el-button>
        <h2 style="margin-top: 6px">作业统计 · {{ data?.title || '' }}</h2>
        <p class="sub" v-if="data">{{ data.courseName }} · {{ data.teachingClassName }} · 截止 {{ shortTime(data.deadline) }} · 总分 {{ data.totalScore }}</p>
      </div>
      <div class="actions">
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <el-button type="primary" @click="router.push(`/teacher/homeworks/${homeworkId}/submissions`)">去批改</el-button>
      </div>
    </div>

    <template v-if="data">
      <div class="stat-grid">
        <div class="stat-card">
          <div><div class="stat-val">{{ data.totalCount }}</div><div class="stat-label">应交人数</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val" style="color: #2f6bff">{{ data.submittedCount }}</div><div class="stat-label">已交人数（含迟交）</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val" style="color: #94a3b8">{{ data.unsubmittedCount }}</div><div class="stat-label">未交人数</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val" style="color: #10b981">{{ data.submitRate }}%</div><div class="stat-label">提交率</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val">{{ data.avgScore ?? '—' }}</div><div class="stat-label">平均分（仅已批改）</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val">{{ data.maxScore ?? '—' }} / {{ data.minScore ?? '—' }}</div><div class="stat-label">最高分 / 最低分</div></div>
        </div>
        <div class="stat-card">
          <div><div class="stat-val">{{ data.gradedCount }} / {{ data.pendingCount }} / {{ data.returnedCount }} / {{ data.lateCount }}</div><div class="stat-label">已批改 / 待批改 / 已退回 / 迟交</div></div>
        </div>
      </div>

      <el-row :gutter="16">
        <el-col :xs="24" :md="14">
          <el-card class="panel-card" shadow="never">
            <template #header>分数段分布（仅已批改）</template>
            <EChart :option="scoreOption" height="290px" />
          </el-card>
        </el-col>
        <el-col :xs="24" :md="10">
          <el-card class="panel-card" shadow="never">
            <template #header>提交与批改状态占比</template>
            <EChart :option="statusOption" height="290px" />
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :xs="24" :lg="12">
          <el-card class="panel-card" shadow="never">
            <template #header>未提交名单（{{ data.unsubmittedStudents?.length || 0 }} 人）</template>
            <el-table :data="data.unsubmittedStudents || []" stripe max-height="320" size="small">
              <el-table-column prop="studentNo" label="学号" width="110" />
              <el-table-column prop="realName" label="姓名" width="90" />
              <el-table-column prop="className" label="行政班" min-width="110" />
              <template #empty><el-empty description="全部已提交" :image-size="60" /></template>
            </el-table>
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="12">
          <el-card class="panel-card" shadow="never">
            <template #header>迟交名单（{{ data.lateStudents?.length || 0 }} 人）</template>
            <el-table :data="data.lateStudents || []" stripe max-height="320" size="small">
              <el-table-column prop="studentNo" label="学号" width="110" />
              <el-table-column prop="realName" label="姓名" width="84" />
              <el-table-column prop="className" label="行政班" width="100" />
              <el-table-column label="提交时间" width="140">
                <template #default="{ row }">{{ shortTime(row.submitTime) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="86">
                <template #default="{ row }">
                  <el-tag :type="SUB_CODE[row.statusCode]?.type" size="small" effect="plain">{{ SUB_CODE[row.statusCode]?.text }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="70">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="router.push(`/teacher/submissions/${row.submissionId}`)">查看</el-button>
                </template>
              </el-table-column>
              <template #empty><el-empty description="无迟交提交" :image-size="60" /></template>
            </el-table>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>