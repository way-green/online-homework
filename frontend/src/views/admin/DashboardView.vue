<template>
  <div class="page" v-loading="loading">
    <div class="hero-banner">
      <div class="hero-chip"><el-icon><DataAnalysis /></el-icon> 教务运行总览</div>
      <h2>{{ greeting() }}，{{ store.user?.realName }}</h2>
      <p>当前共有 {{ stats.majorCount }} 个专业、{{ stats.classCount }} 个班级、{{ stats.courseCount }} 门课程与 {{ stats.teachClassCount }} 个教学班，{{ stats.studentCount }} 名学生正在使用码上作业。</p>
      <div class="hero-actions">
        <el-button round @click="$router.push('/admin/users')"><el-icon><UserFilled /></el-icon>&nbsp;用户管理</el-button>
        <el-button round @click="$router.push('/admin/teach-classes')"><el-icon><Management /></el-icon>&nbsp;教学班管理</el-button>
        <el-button round @click="$router.push('/admin/courses')"><el-icon><Reading /></el-icon>&nbsp;课程管理</el-button>
      </div>
    </div>

    <div class="grid grid-4">
      <div class="stat-card">
        <div class="icon-wrap"><el-icon><UserFilled /></el-icon></div>
        <div><div class="stat-val">{{ stats.studentCount ?? 0 }}</div><div class="stat-label">在册学生</div></div>
      </div>
      <div class="stat-card mint">
        <div class="icon-wrap"><el-icon><Reading /></el-icon></div>
        <div><div class="stat-val">{{ stats.courseCount ?? 0 }}</div><div class="stat-label">开设课程 / {{ stats.teachClassCount ?? 0 }} 个教学班</div></div>
      </div>
      <div class="stat-card amber">
        <div class="icon-wrap"><el-icon><Document /></el-icon></div>
        <div><div class="stat-val">{{ stats.assignmentCount ?? 0 }}</div><div class="stat-label">累计发布作业</div></div>
      </div>
      <div class="stat-card rose">
        <div class="icon-wrap"><el-icon><EditPen /></el-icon></div>
        <div><div class="stat-val">{{ stats.pendingGradeCount ?? 0 }}</div><div class="stat-label">待批改提交 · {{ stats.pendingAppealCount ?? 0 }} 条申诉待处理</div></div>
      </div>
    </div>

    <div class="grid grid-3">
      <div class="app-card">
        <div class="card-title"><h3>各专业学生规模</h3></div>
        <ChartPanel :option="majorOption" :height="270" />
      </div>
      <div class="app-card">
        <div class="card-title"><h3>课程平均得分率</h3></div>
        <ChartPanel :option="courseOption" :height="270" />
      </div>
      <div class="app-card">
        <div class="card-title"><h3>全校成绩等级分布</h3></div>
        <ChartPanel :option="distOption" :height="270" />
      </div>
    </div>

    <div class="grid" style="grid-template-columns: 1.6fr 1fr;">
      <div class="app-card">
        <div class="card-title"><h3>课程运行明细</h3><span class="small muted">按平均得分率排序</span></div>
        <div class="table-scroll">
          <el-table :data="courseStats" stripe>
            <el-table-column prop="name" label="课程" min-width="150" />
            <el-table-column prop="teachClassCount" label="教学班" width="80" align="center" />
            <el-table-column prop="assignmentCount" label="作业数" width="80" align="center" />
            <el-table-column prop="submissionCount" label="提交数" width="80" align="center" />
            <el-table-column label="平均得分率" min-width="150">
              <template #default="{ row }">
                <div class="flex items-center gap-8">
                  <el-progress :percentage="Math.round(row.avgRate || 0)" :stroke-width="8" :show-text="false" :color="rateColor(row.avgRate)" style="flex:1" />
                  <span class="strong" :style="{ color: rateColor(row.avgRate), minWidth: '44px' }">{{ row.avgRate ?? 0 }}%</span>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <div class="app-card">
        <div class="card-title"><h3>学期分布</h3></div>
        <ChartPanel :option="semesterOption" :height="220" />
        <div class="mt-12">
          <div class="flex justify-between items-center" style="padding:8px 0;border-top:1px dashed var(--ch-border);">
            <span class="muted small">已批改提交</span><b>{{ stats.gradedCount ?? 0 }} / {{ stats.submissionCount ?? 0 }}</b>
          </div>
          <div class="flex justify-between items-center" style="padding:8px 0;">
            <span class="muted small">教师 / 助教</span><b>{{ stats.teacherCount ?? 0 }} / {{ stats.assistantCount ?? 0 }}</b>
          </div>
        </div>
      </div>
    </div>

    <div class="app-card">
      <div class="card-title"><h3>最近发布的作业</h3><el-button link type="primary" @click="$router.push('/admin/teach-classes')">查看教学班 →</el-button></div>
      <div class="table-scroll">
        <el-table :data="recentAssignments" stripe>
          <el-table-column prop="title" label="作业标题" min-width="190" show-overflow-tooltip />
          <el-table-column prop="courseName" label="课程" min-width="120" />
          <el-table-column prop="teachClassName" label="教学班" min-width="190" show-overflow-tooltip />
          <el-table-column prop="teacherName" label="任课教师" width="90" />
          <el-table-column label="提交情况" width="150">
            <template #default="{ row }">
              <span class="small">{{ row.gradedCount ?? 0 }} 已批 / {{ row.pendingCount ?? 0 }} 待批 / 共 {{ row.studentCount ?? 0 }} 人</span>
            </template>
          </el-table-column>
          <el-table-column label="截止时间" width="140">
            <template #default="{ row }">{{ fmtDateTime(row.deadline) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="asgStatusTag(row.status)" effect="light">{{ asgStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getAdminDashboard } from '../../api'
import { useUserStore } from '../../store/user'
import { fmtDateTime, asgStatusLabel, asgStatusTag, rateColor, greeting } from '../../utils/format'
import ChartPanel from '../../components/ChartPanel.vue'

const store = useUserStore()
const loading = ref(true)
const data = ref({})
const stats = computed(() => data.value.stats || {})
const courseStats = computed(() => data.value.courseStats || [])
const recentAssignments = computed(() => data.value.recentAssignments || [])

const majorOption = computed(() => {
  const list = data.value.majorStats || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 10, right: 18, top: 20, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: list.map((i) => i.name), axisLabel: { color: '#64748b', interval: 0, fontSize: 11, margin: 10, rotate: 22, formatter: (v) => (v.length > 6 ? v.slice(0, 6) + '…' : v) }, axisLine: { lineStyle: { color: '#e2e8f0' } } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8' } },
    series: [{
      type: 'bar', data: list.map((i) => i.studentCount), barWidth: 26,
      itemStyle: { borderRadius: [8, 8, 0, 0], color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: '#6366f1' }, { offset: 1, color: '#a5b4fc' }] } },
      label: { show: true, position: 'top', color: '#4338ca', fontWeight: 600 },
    }],
  }
})

const courseOption = computed(() => {
  const list = courseStats.value
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}<br/>平均得分率：<b>${p[0].value}%</b>` },
    grid: { left: 10, right: 22, top: 16, bottom: 10, containLabel: true },
    xAxis: { type: 'value', max: 100, interval: 25, splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8', fontSize: 10, hideOverlap: true, formatter: '{value}%' } },
    yAxis: { type: 'category', data: list.map((i) => i.name), inverse: true, axisLabel: { color: '#475569', fontSize: 11 }, axisLine: { show: false }, axisTick: { show: false } },
    series: [{
      type: 'bar', data: list.map((i) => ({ value: i.avgRate, itemStyle: { color: rateColor(i.avgRate), borderRadius: [0, 8, 8, 0] } })), barWidth: 14,
      label: { show: true, position: 'right', color: '#475569', fontSize: 11, formatter: '{c}%' },
    }],
  }
})

const distOption = computed(() => {
  const list = data.value.distribution || []
  const colorMap = { 优秀: '#10b981', 良好: '#4f46e5', 中等: '#0ea5e9', 及格: '#f59e0b', 不及格: '#f43f5e' }
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 人次（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#64748b', fontSize: 11 } },
    series: [{
      type: 'pie', radius: ['46%', '72%'], center: ['50%', '44%'], avoidLabelOverlap: true,
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      data: list.map((i) => ({ name: i.name, value: i.value, itemStyle: { color: colorMap[i.name] || '#94a3b8' } })),
    }],
  }
})

const semesterOption = computed(() => {
  const list = data.value.semesterStats || []
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 8, right: 16, top: 20, bottom: 6, containLabel: true },
    xAxis: { type: 'category', data: list.map((i) => i.semester), axisLabel: { color: '#64748b', fontSize: 11 }, axisLine: { lineStyle: { color: '#e2e8f0' } } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8' } },
    series: [{
      type: 'bar', data: list.map((i) => i.count), barWidth: 30,
      itemStyle: { borderRadius: [8, 8, 0, 0], color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: '#10b981' }, { offset: 1, color: '#a7f3d0' }] } },
      label: { show: true, position: 'top', color: '#059669', fontWeight: 600 },
    }],
  }
})

onMounted(async () => {
  try {
    data.value = await getAdminDashboard()
  } finally {
    loading.value = false
  }
})
</script>