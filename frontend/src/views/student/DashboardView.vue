<template>
  <div class="page" v-loading="loading">
    <div class="hero-banner">
      <div class="hero-chip"><el-icon><School /></el-icon>{{ store.user?.majorName }} · {{ store.user?.className }} · {{ store.user?.studentNo }}</div>
      <h2>{{ greeting() }}，{{ store.user?.realName }}同学</h2>
      <p>
        <template v-if="data.todoCount">你还有 <b>{{ data.todoCount }}</b> 份作业等待完成，最近的截止时间是 {{ nextDeadline }}。</template>
        <template v-else>当前没有待完成的作业，可以去看看错题本或学情分析，查漏补缺。</template>
      </p>
      <div class="hero-actions">
        <el-button round type="success" @click="$router.push('/student/assignments')"><el-icon><Notebook /></el-icon>&nbsp;去写作业</el-button>
        <el-button round @click="$router.push('/student/analytics')"><el-icon><TrendCharts /></el-icon>&nbsp;成绩与学情</el-button>
        <el-button round @click="$router.push('/student/wrongbook')"><el-icon><Collection /></el-icon>&nbsp;错题本</el-button>
      </div>
    </div>

    <div class="grid grid-4">
      <div class="stat-card amber">
        <div class="icon-wrap"><el-icon><Timer /></el-icon></div>
        <div><div class="stat-val">{{ data.todoCount ?? 0 }}</div><div class="stat-label">待完成作业</div></div>
      </div>
      <div class="stat-card mint">
        <div class="icon-wrap"><el-icon><Medal /></el-icon></div>
        <div><div class="stat-val">{{ data.avgRate ?? 0 }}%</div><div class="stat-label">已批改作业平均得分率（{{ data.gradedCount ?? 0 }} 次）</div></div>
      </div>
      <div class="stat-card">
        <div class="icon-wrap"><el-icon><Collection /></el-icon></div>
        <div><div class="stat-val">{{ data.wrongCount ?? 0 }}</div><div class="stat-label">错题本题目数</div></div>
      </div>
      <div class="stat-card rose">
        <div class="icon-wrap"><el-icon><Bell /></el-icon></div>
        <div><div class="stat-val">{{ data.unread ?? 0 }}</div><div class="stat-label">未读通知</div></div>
      </div>
    </div>

    <div class="grid" style="grid-template-columns: 1.15fr 1fr;">
      <div class="app-card">
        <div class="card-title"><h3>待完成作业</h3><el-button link type="primary" @click="$router.push('/student/assignments')">全部作业 →</el-button></div>
        <el-empty v-if="!(data.todoList || []).length" description="暂无待完成作业，真棒！" :image-size="80" />
        <div v-for="a in data.todoList || []" :key="a.id" class="todo-item">
          <div class="todo-icon"><el-icon><Document /></el-icon></div>
          <div style="flex:1;min-width:0">
            <div class="flex items-center gap-8 flex-wrap">
              <b class="todo-title">{{ a.title }}</b>
              <el-tag v-if="a.allowLate" type="warning" size="small" effect="plain">可迟交·扣{{ a.latePenalty }}%</el-tag>
            </div>
            <div class="small muted mt-8">{{ a.courseName }} · {{ a.totalScore }} 分 · {{ a.questionCount }} 题 · 截止 {{ fmtDateTime(a.deadline) }}</div>
            <div class="small mt-8" :style="{ color: remainColor(a.deadline), fontWeight: 600 }">
              <el-icon><Clock /></el-icon> {{ remainText(a.deadline) }}
            </div>
          </div>
          <el-button type="primary" round @click="$router.push(`/student/assignments/${a.id}`)">去完成</el-button>
        </div>
      </div>

      <div class="app-card">
        <div class="card-title"><h3>知识点掌握画像</h3><span class="small muted">已批改作答</span></div>
        <ChartPanel v-if="(data.knowledge || []).length" :option="radarOption" :height="280" />
        <el-empty v-else description="完成并批改作业后即可生成画像" :image-size="80" />
        <div v-if="weakKps.length" class="weak-tip">
          <el-icon><WarningFilled /></el-icon>
          <span>薄弱知识点：<b v-for="k in weakKps" :key="k.name" style="margin-right:8px">{{ k.name }}（{{ k.mastery }}%）</b> 建议优先复习并重做错题。</span>
        </div>
      </div>
    </div>

    <div class="app-card">
      <div class="card-title"><h3>最近批改的成绩</h3><el-button link type="primary" @click="$router.push('/student/analytics')">查看趋势 →</el-button></div>
      <el-empty v-if="!(data.recentGraded || []).length" description="暂无已批改作业" :image-size="80" />
      <div v-else class="table-scroll">
        <el-table :data="data.recentGraded || []" stripe>
          <el-table-column label="作业" min-width="220">
            <template #default="{ row }">
              <div class="strong" style="color:var(--ch-ink)">{{ row.title }}</div>
              <div class="small muted">{{ row.courseName }} · 批改于 {{ fmtDateTime(row.gradedAt) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="最终得分" width="130" align="center">
            <template #default="{ row }">
              <b style="font-size:16px;color:#4338ca">{{ row.myScore }}</b><span class="muted small"> / {{ row.totalScore }}</span>
              <div v-if="row.rawScore !== row.myScore" class="small muted">原始 {{ row.rawScore }}（迟交扣分）</div>
            </template>
          </el-table-column>
          <el-table-column label="得分率" min-width="180">
            <template #default="{ row }">
              <div class="flex items-center gap-8">
                <el-progress :percentage="Math.round(row.rate || 0)" :stroke-width="8" :show-text="false" :color="rateColor(row.rate)" style="flex:1" />
                <b :style="{ color: rateColor(row.rate), minWidth: '52px' }">{{ row.rate }}%</b>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="110" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="$router.push(`/student/assignments/${row.assignmentId}`)">查看详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getStudentDashboard } from '../../api'
import { useUserStore } from '../../store/user'
import { fmtDateTime, rateColor, greeting, fmtSeconds } from '../../utils/format'
import ChartPanel from '../../components/ChartPanel.vue'

const store = useUserStore()
const loading = ref(true)
const data = ref({})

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
        areaStyle: { color: 'rgba(16, 185, 129, 0.2)' }, lineStyle: { color: '#10b981', width: 2.5 },
        itemStyle: { color: '#4f46e5', borderColor: '#fff', borderWidth: 2 }, symbolSize: 6,
      }],
    }],
  }
})

const weakKps = computed(() => (data.value.knowledge || []).filter((k) => k.mastery < 60).slice(0, 3))

const nextDeadline = computed(() => {
  const list = (data.value.todoList || []).slice().sort((a, b) => new Date(a.deadline) - new Date(b.deadline))
  return list.length ? fmtDateTime(list[0].deadline) : '—'
})

function remainMs(deadline) {
  return new Date(String(deadline).replace(' ', 'T')).getTime() - Date.now()
}
function remainText(deadline) {
  const ms = remainMs(deadline)
  if (ms <= 0) return '已超过截止时间（可迟交，将按比例扣分）'
  return '距截止还有 ' + fmtSeconds(Math.floor(ms / 1000))
}
function remainColor(deadline) {
  const ms = remainMs(deadline)
  if (ms <= 0) return '#e11d48'
  if (ms < 2 * 86400000) return '#d97706'
  return '#059669'
}

onMounted(async () => {
  try {
    data.value = await getStudentDashboard()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.todo-item { display: flex; align-items: center; gap: 12px; padding: 14px 0; border-bottom: 1px dashed var(--ch-border); flex-wrap: wrap; }
.todo-item:last-child { border-bottom: none; }
.todo-icon { width: 42px; height: 42px; border-radius: 12px; background: #eef2ff; color: #4f46e5; display: flex; align-items: center; justify-content: center; font-size: 20px; flex-shrink: 0; }
.todo-title { color: var(--ch-ink); font-size: 14.5px; }
.weak-tip { display: flex; gap: 8px; align-items: flex-start; margin-top: 10px; padding: 10px 12px; border-radius: 12px; background: #fff7ed; border: 1px solid #fed7aa; color: #9a3412; font-size: 12.5px; line-height: 1.7; }
</style>