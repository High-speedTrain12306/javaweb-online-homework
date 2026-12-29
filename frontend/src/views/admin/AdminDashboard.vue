<script setup>
import { computed, onMounted, ref } from 'vue'
import { Collection, Notebook, OfficeBuilding, Reading, School, User } from '@element-plus/icons-vue'
import { getDashboardStats } from '@/api/admin'
import EChart from '@/components/EChart.vue'

const loading = ref(true)
const stats = ref(null)

const cards = computed(() => {
  const s = stats.value || {}
  return [
    { label: '学院', value: s.collegeCount, icon: OfficeBuilding, bg: 'linear-gradient(135deg,#2f6bff,#5aa8ff)' },
    { label: '专业', value: s.majorCount, icon: Collection, bg: 'linear-gradient(135deg,#6a5cff,#9b8bff)' },
    { label: '行政班', value: s.classCount, icon: School, bg: 'linear-gradient(135deg,#0ea5a4,#3fd0c9)' },
    { label: '教师', value: s.teacherCount, icon: User, bg: 'linear-gradient(135deg,#f59e0b,#fbbf24)' },
    { label: '学生', value: s.studentCount, icon: User, bg: 'linear-gradient(135deg,#10b981,#4ade80)' },
    { label: '课程', value: s.courseCount, icon: Reading, bg: 'linear-gradient(135deg,#ec4899,#f472b6)' },
    { label: '教学班', value: s.teachingClassCount, icon: Notebook, bg: 'linear-gradient(135deg,#ef4444,#f87171)' },
  ]
})

const majorOption = computed(() => {
  const list = stats.value?.majorStudentStats || []
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 44, right: 18, top: 28, bottom: 34 },
    xAxis: {
      type: 'category',
      data: list.map((x) => x.majorName),
      axisLabel: { interval: 0, fontSize: 11, width: 76, overflow: 'break' },
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      name: '学生人数',
      type: 'bar',
      barMaxWidth: 34,
      itemStyle: { color: '#2f6bff', borderRadius: [6, 6, 0, 0] },
      label: { show: true, position: 'top' },
      data: list.map((x) => x.studentCount),
    }],
  }
})

const classOption = computed(() => {
  const list = [...(stats.value?.teachingClassStats || [])].reverse()
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { top: 0, itemWidth: 12, itemHeight: 10 },
    grid: { left: 150, right: 24, top: 30, bottom: 20 },
    xAxis: { type: 'value', minInterval: 1 },
    yAxis: {
      type: 'category',
      data: list.map((x) => x.teachingClassName),
      axisLabel: { fontSize: 11, width: 136, overflow: 'truncate' },
    },
    series: [
      { name: '已选人数', type: 'bar', barMaxWidth: 12, itemStyle: { color: '#2f6bff', borderRadius: [0, 4, 4, 0] }, data: list.map((x) => x.selectedCount) },
      { name: '容量', type: 'bar', barMaxWidth: 12, itemStyle: { color: '#c7d6f5', borderRadius: [0, 4, 4, 0] }, data: list.map((x) => x.capacity) },
    ],
  }
})

onMounted(async () => {
  try {
    stats.value = await getDashboardStats()
  } catch {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>管理员工作台</h2>
        <p class="sub">全局教学基础数据概览</p>
      </div>
    </div>

    <div class="stat-grid">
      <div v-for="c in cards" :key="c.label" class="stat-card">
        <div class="stat-icon" :style="{ background: c.bg }"><el-icon><component :is="c.icon" /></el-icon></div>
        <div>
          <div class="stat-val">{{ c.value ?? '—' }}</div>
          <div class="stat-label">{{ c.label }}</div>
        </div>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <el-card class="panel-card" shadow="never">
          <template #header>各专业学生人数</template>
          <EChart v-if="stats" :option="majorOption" height="280px" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card class="panel-card" shadow="never">
          <template #header>各教学班选课人数 / 容量</template>
          <EChart v-if="stats" :option="classOption" height="280px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>