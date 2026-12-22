<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>成绩与学情</h2>
        <p>每一次作业的得分趋势、各知识点掌握度与错题知识点分布，帮你看清自己的强项与短板</p>
      </div>
      <div class="actions">
        <el-button @click="$router.push('/student/wrongbook')"><el-icon><Collection /></el-icon>&nbsp;去错题本</el-button>
      </div>
    </div>

    <div class="grid grid-4">
      <div class="stat-card">
        <div class="icon-wrap"><el-icon><Medal /></el-icon></div>
        <div><div class="stat-val">{{ data.avgRate ?? 0 }}%</div><div class="stat-label">平均得分率（{{ data.gradedCount ?? 0 }} 次已批改）</div></div>
      </div>
      <div class="stat-card mint">
        <div class="icon-wrap"><el-icon><TrendCharts /></el-icon></div>
        <div><div class="stat-val">{{ bestRate }}%</div><div class="stat-label">历史最高得分率</div></div>
      </div>
      <div class="stat-card amber">
        <div class="icon-wrap"><el-icon><Collection /></el-icon></div>
        <div><div class="stat-val">{{ data.wrongCount ?? 0 }}</div><div class="stat-label">错题本收录题目</div></div>
      </div>
      <div class="stat-card rose">
        <div class="icon-wrap"><el-icon><Timer /></el-icon></div>
        <div><div class="stat-val">{{ (data.todoCount ?? 0) + (data.submittedCount ?? 0) }}</div><div class="stat-label">待完成 {{ data.todoCount ?? 0 }} · 待批改 {{ data.submittedCount ?? 0 }}</div></div>
      </div>
    </div>

    <div class="grid" style="grid-template-columns: 1.35fr 1fr;">
      <div class="app-card">
        <div class="card-title"><h3>成绩趋势</h3><span class="small muted">按批改时间排序的最终得分率</span></div>
        <ChartPanel v-if="(data.trend || []).length" :option="trendOption" :height="300" />
        <el-empty v-else description="还没有已批改的作业" :image-size="80" />
      </div>
      <div class="app-card">
        <div class="card-title"><h3>知识点掌握度</h3><span class="small muted">已批改作答得分率</span></div>
        <ChartPanel v-if="(data.knowledge || []).length" :option="radarOption" :height="300" />
        <el-empty v-else description="暂无知识点数据" :image-size="80" />
      </div>
    </div>

    <div class="grid" style="grid-template-columns: 1fr 1.35fr;">
      <div class="app-card">
        <div class="card-title"><h3>错题知识点分布</h3></div>
        <ChartPanel v-if="(data.wrongKp || []).length" :option="wrongKpOption" :height="280" />
        <el-empty v-else description="暂时没有错题，继续保持！" :image-size="80" />
      </div>
      <div class="app-card">
        <div class="card-title"><h3>作业成绩明细</h3></div>
        <div class="table-scroll">
          <el-table :data="trendDesc" stripe>
            <el-table-column label="作业" min-width="190">
              <template #default="{ row }">
                <div class="strong" style="color:var(--ch-ink)">{{ row.title }}</div>
                <div class="small muted">{{ row.courseName }} · {{ fmtDateTime(row.gradedAt) }}</div>
              </template>
            </el-table-column>
            <el-table-column label="得分" width="110" align="center">
              <template #default="{ row }">
                <b style="color:#4338ca">{{ row.myScore }}</b><span class="muted small"> / {{ row.totalScore }}</span>
                <div v-if="row.rawScore !== row.myScore" class="small muted">原始 {{ row.rawScore }}</div>
              </template>
            </el-table-column>
            <el-table-column label="得分率" min-width="150">
              <template #default="{ row }">
                <div class="flex items-center gap-8">
                  <el-progress :percentage="Math.round(row.rate)" :stroke-width="8" :show-text="false" :color="rateColor(row.rate)" style="flex:1" />
                  <b :style="{ color: rateColor(row.rate), minWidth: '48px' }">{{ row.rate }}%</b>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="86" align="center">
              <template #default="{ row }">
                <el-button link type="primary" @click="$router.push(`/student/assignments/${row.assignmentId}`)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getStudentAnalytics } from '../../api'
import { fmtDateTime, rateColor } from '../../utils/format'
import ChartPanel from '../../components/ChartPanel.vue'

const loading = ref(true)
const data = ref({})
const trendDesc = computed(() => [...(data.value.trend || [])].reverse())
const bestRate = computed(() => {
  const rates = (data.value.trend || []).map((t) => Number(t.rate) || 0)
  return rates.length ? Math.max(...rates) : 0
})

const trendOption = computed(() => {
  const list = data.value.trend || []
  return {
    tooltip: {
      trigger: 'axis',
      formatter: (p) => {
        const t = list[p[0].dataIndex]
        return `${t.title}<br/>最终得分：${t.myScore} / ${t.totalScore}<br/>得分率：<b>${t.rate}%</b>${t.rawScore !== t.myScore ? `<br/>原始得分率：${Math.round(t.rawScore * 1000 / t.totalScore) / 10}%` : ''}`
      },
    },
    grid: { left: 12, right: 22, top: 30, bottom: 16, containLabel: true },
    xAxis: {
      type: 'category', boundaryGap: false,
      data: list.map((t) => t.title.length > 7 ? t.title.slice(0, 7) + '…' : t.title),
      axisLabel: { color: '#64748b', fontSize: 11 }, axisLine: { lineStyle: { color: '#e2e8f0' } },
    },
    yAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8', formatter: '{value}%' } },
    series: [{
      type: 'line', smooth: true, symbolSize: 9,
      data: list.map((t) => t.rate),
      lineStyle: { width: 3, color: '#4f46e5' },
      itemStyle: { color: '#10b981', borderColor: '#fff', borderWidth: 2 },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(79,70,229,0.28)' }, { offset: 1, color: 'rgba(79,70,229,0.02)' }] } },
      label: { show: true, position: 'top', color: '#4338ca', fontWeight: 600, formatter: '{c}%' },
      markLine: { silent: true, symbol: 'none', lineStyle: { color: '#f59e0b', type: 'dashed' }, data: [{ yAxis: 60, label: { formatter: '及格线 60%', color: '#b45309', fontSize: 11 } }] },
    }],
  }
})

const radarOption = computed(() => {
  const list = (data.value.knowledge || []).slice(0, 8)
  return {
    tooltip: { trigger: 'item' },
    radar: {
      indicator: list.map((i) => ({ name: i.name, max: 100 })),
      radius: '64%', center: ['50%', '52%'],
      axisName: { color: '#475569', fontSize: 11.5 },
      splitLine: { lineStyle: { color: '#e2e8f0' } },
      splitArea: { areaStyle: { color: ['rgba(238,242,255,0.35)', 'rgba(255,255,255,0.4)'] } },
      axisLine: { lineStyle: { color: '#e2e8f0' } },
    },
    series: [{
      type: 'radar',
      data: [{
        value: list.map((i) => i.mastery), name: '掌握度',
        areaStyle: { color: 'rgba(79, 70, 229, 0.22)' }, lineStyle: { color: '#4f46e5', width: 2.5 },
        itemStyle: { color: '#10b981', borderColor: '#fff', borderWidth: 2 }, symbolSize: 6,
      }],
    }],
  }
})

const wrongKpOption = computed(() => {
  const list = data.value.wrongKp || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}：<b>${p[0].value}</b> 道错题` },
    grid: { left: 10, right: 30, top: 10, bottom: 10, containLabel: true },
    xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8' } },
    yAxis: { type: 'category', inverse: true, data: list.map((i) => i.name), axisLabel: { color: '#475569', fontSize: 11.5 }, axisLine: { show: false }, axisTick: { show: false } },
    series: [{
      type: 'bar', barWidth: 14,
      data: list.map((i) => i.wrongCount),
      itemStyle: { color: { type: 'linear', x: 0, y: 0, x2: 1, y2: 0, colorStops: [{ offset: 0, color: '#fb7185' }, { offset: 1, color: '#f59e0b' }] }, borderRadius: [0, 8, 8, 0] },
      label: { show: true, position: 'right', color: '#475569', fontWeight: 600 },
    }],
  }
})

onMounted(async () => {
  try {
    data.value = await getStudentAnalytics()
  } finally {
    loading.value = false
  }
})
</script>