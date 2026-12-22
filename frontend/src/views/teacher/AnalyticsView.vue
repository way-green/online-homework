<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>学情分析</h2>
        <p>从成绩分布、知识点掌握度、学生排名与逐次作业表现多维度诊断教学效果</p>
      </div>
      <div class="actions">
        <el-select v-model="tcId" placeholder="选择教学班" style="width: 280px" @change="load">
          <el-option v-for="tc in teachClasses" :key="tc.id" :label="`${tc.name} · ${tc.semester}`" :value="tc.id" />
        </el-select>
        <el-button @click="load"><el-icon><Refresh /></el-icon>&nbsp;刷新</el-button>
      </div>
    </div>

    <template v-if="tcId">
      <div class="grid grid-4">
        <div class="stat-card">
          <div class="icon-wrap"><el-icon><UserFilled /></el-icon></div>
          <div><div class="stat-val">{{ data.studentCount ?? 0 }}</div><div class="stat-label">教学班学生数</div></div>
        </div>
        <div class="stat-card mint">
          <div class="icon-wrap"><el-icon><TrendCharts /></el-icon></div>
          <div><div class="stat-val">{{ data.avgRate ?? 0 }}%</div><div class="stat-label">平均得分率（含迟交扣分）</div></div>
        </div>
        <div class="stat-card blue">
          <div class="icon-wrap"><el-icon><DataLine /></el-icon></div>
          <div><div class="stat-val">{{ data.avgRawRate ?? 0 }}%</div><div class="stat-label">平均原始得分率</div></div>
        </div>
        <div class="stat-card amber">
          <div class="icon-wrap"><el-icon><DocumentChecked /></el-icon></div>
          <div><div class="stat-val">{{ data.gradedCount ?? 0 }}</div><div class="stat-label">已批改提交份数</div></div>
        </div>
      </div>

      <div class="grid grid-2">
        <div class="app-card">
          <div class="card-title"><h3>成绩等级分布</h3><span class="small muted">按最终得分率：优秀≥90%，良好 80-89%，中等 70-79%，及格 60-69%</span></div>
          <ChartPanel :option="distOption" :height="280" />
        </div>
        <div class="app-card">
          <div class="card-title"><h3>知识点掌握度雷达</h3><span class="small muted">已批改作答在各知识点的平均得分率</span></div>
          <ChartPanel v-if="(data.knowledge || []).length" :option="radarOption" :height="280" />
          <el-empty v-else description="暂无已批改数据" :image-size="80" />
        </div>
      </div>

      <div class="grid" style="grid-template-columns: 1.4fr 1fr;">
        <div class="app-card">
          <div class="card-title"><h3>各次作业平均得分率</h3></div>
          <ChartPanel v-if="(data.assignments || []).length" :option="asgOption" :height="270" />
          <el-empty v-else description="暂无作业" :image-size="80" />
        </div>
        <div class="app-card">
          <div class="card-title"><h3>提交状态</h3></div>
          <ChartPanel :option="statusOption" :height="270" />
        </div>
      </div>

      <div class="app-card">
        <div class="card-title"><h3>学生成绩排名</h3><span class="small muted">按平均得分率排序，共 {{ (data.ranking || []).length }} 人</span></div>
        <div class="table-scroll">
          <el-table :data="data.ranking || []" stripe>
            <el-table-column label="排名" width="76" align="center">
              <template #default="{ $index }">
                <span class="rank-badge" :class="'r' + ($index + 1)">{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="studentName" label="姓名" width="100">
              <template #default="{ row }"><b>{{ row.studentName }}</b></template>
            </el-table-column>
            <el-table-column prop="className" label="行政班" width="110" />
            <el-table-column prop="gradedCount" label="已批改次数" width="100" align="center" />
            <el-table-column label="平均得分率" min-width="200">
              <template #default="{ row }">
                <div class="flex items-center gap-8">
                  <el-progress :percentage="Math.round(row.avgRate || 0)" :stroke-width="8" :show-text="false" :color="rateColor(row.avgRate)" style="flex:1" />
                  <b :style="{ color: rateColor(row.avgRate), minWidth: '52px' }">{{ row.avgRate ?? 0 }}%</b>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="原始得分率" width="110" align="center">
              <template #default="{ row }">{{ row.avgRawRate ?? 0 }}%</template>
            </el-table-column>
            <el-table-column label="迟交次数" width="90" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.lateCount" type="danger" size="small" effect="light">{{ row.lateCount }} 次</el-tag>
                <span v-else class="muted">0</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <div class="app-card">
        <div class="card-title"><h3>作业提交与成绩明细</h3></div>
        <div class="table-scroll">
          <el-table :data="data.assignments || []" stripe>
            <el-table-column prop="title" label="作业" min-width="200" show-overflow-tooltip />
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }"><el-tag :type="asgStatusTag(row.status)" effect="light" size="small">{{ asgStatusLabel(row.status) }}</el-tag></template>
            </el-table-column>
            <el-table-column label="提交 / 已批改 / 人数" width="160" align="center">
              <template #default="{ row }">{{ row.submittedCount }} / {{ row.gradedCount }} / {{ row.studentCount }}</template>
            </el-table-column>
            <el-table-column label="平均分" width="100" align="center">
              <template #default="{ row }">
                <span v-if="row.gradedCount">{{ row.avgScore }} / {{ row.totalScore }}</span>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
            <el-table-column label="平均得分率" min-width="170">
              <template #default="{ row }">
                <div v-if="row.gradedCount" class="flex items-center gap-8">
                  <el-progress :percentage="Math.round(row.avgRate || 0)" :stroke-width="8" :show-text="false" :color="rateColor(row.avgRate)" style="flex:1" />
                  <b :style="{ color: rateColor(row.avgRate), minWidth: '48px' }">{{ row.avgRate }}%</b>
                </div>
                <span v-else class="muted small">暂无已批改提交</span>
              </template>
            </el-table-column>
            <el-table-column label="截止时间" width="150">
              <template #default="{ row }">{{ fmtDateTime(row.deadline) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getTeachClasses, getClassAnalytics } from '../../api'
import { fmtDateTime, asgStatusLabel, asgStatusTag, rateColor } from '../../utils/format'
import ChartPanel from '../../components/ChartPanel.vue'

const route = useRoute()
const teachClasses = ref([])
const tcId = ref(route.query.tc ? Number(route.query.tc) : null)
const loading = ref(false)
const data = ref({})

const distColors = { 优秀: '#10b981', 良好: '#4f46e5', 中等: '#0ea5e9', 及格: '#f59e0b', 不及格: '#f43f5e' }

const distOption = computed(() => {
  const list = data.value.distribution || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}：<b>${p[0].value}</b> 人次` },
    grid: { left: 10, right: 20, top: 24, bottom: 10, containLabel: true },
    xAxis: { type: 'category', data: list.map((i) => i.name), axisLabel: { color: '#475569', fontSize: 12 }, axisLine: { lineStyle: { color: '#e2e8f0' } } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8' } },
    series: [{
      type: 'bar', barWidth: 34,
      data: list.map((i) => ({ value: i.value, itemStyle: { color: distColors[i.name] || '#94a3b8', borderRadius: [10, 10, 0, 0] } })),
      label: { show: true, position: 'top', color: '#475569', fontWeight: 600 },
    }],
  }
})

const radarOption = computed(() => {
  const list = data.value.knowledge || []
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
        value: list.map((i) => i.mastery),
        name: '知识点掌握度',
        areaStyle: { color: 'rgba(79, 70, 229, 0.22)' },
        lineStyle: { color: '#4f46e5', width: 2.5 },
        itemStyle: { color: '#10b981', borderColor: '#fff', borderWidth: 2 },
        symbolSize: 6,
      }],
    }],
  }
})

const asgOption = computed(() => {
  const list = data.value.assignments || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}<br/>平均得分率：<b>${p[0].value === '-' ? '暂无' : p[0].value + '%'}</b>` },
    grid: { left: 10, right: 20, top: 26, bottom: 30, containLabel: true },
    xAxis: {
      type: 'category', data: list.map((i) => i.title.length > 8 ? i.title.slice(0, 8) + '…' : i.title),
      axisLabel: { color: '#475569', fontSize: 11, interval: 0, rotate: list.length > 5 ? 20 : 0 },
      axisLine: { lineStyle: { color: '#e2e8f0' } },
    },
    yAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8', formatter: '{value}%' } },
    series: [{
      type: 'bar', barWidth: 30,
      data: list.map((i) => (i.gradedCount ? { value: i.avgRate, itemStyle: { color: rateColor(i.avgRate), borderRadius: [8, 8, 0, 0] } } : { value: 0, itemStyle: { color: '#e2e8f0', borderRadius: [8, 8, 0, 0] } })),
      label: { show: true, position: 'top', color: '#475569', fontSize: 11, formatter: (p) => (list[p.dataIndex].gradedCount ? p.value + '%' : '待批改') },
    }],
  }
})

const statusOption = computed(() => {
  const s = data.value.submissionStatus || {}
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 份（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#64748b', fontSize: 11 } },
    series: [{
      type: 'pie', radius: ['46%', '72%'], center: ['50%', '44%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      data: [
        { name: '已批改', value: s.graded || 0, itemStyle: { color: '#10b981' } },
        { name: '待批改', value: s.submitted || 0, itemStyle: { color: '#f59e0b' } },
        { name: '草稿中', value: s.draft || 0, itemStyle: { color: '#4f46e5' } },
        { name: '未提交', value: s.notSubmitted || 0, itemStyle: { color: '#cbd5e1' } },
      ],
    }],
  }
})

async function load() {
  if (!tcId.value) return
  loading.value = true
  try {
    data.value = await getClassAnalytics(tcId.value)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  teachClasses.value = await getTeachClasses()
  if (!tcId.value && teachClasses.value.length) tcId.value = teachClasses.value[0].id
  load()
})
</script>

<style scoped>
.rank-badge {
  display: inline-flex; width: 26px; height: 26px; border-radius: 8px; align-items: center; justify-content: center;
  font-weight: 700; font-size: 12.5px; background: #f1f5f9; color: #64748b;
}
.rank-badge.r1 { background: linear-gradient(135deg, #fbbf24, #f59e0b); color: #fff; }
.rank-badge.r2 { background: linear-gradient(135deg, #cbd5e1, #94a3b8); color: #fff; }
.rank-badge.r3 { background: linear-gradient(135deg, #fdba74, #fb923c); color: #fff; }
</style>