<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="flex items-center gap-8">
          <el-button circle size="small" @click="$router.push('/teacher/assignments')"><el-icon><ArrowLeft /></el-icon></el-button>
          <h2 style="margin:0">{{ asg.title || '作业详情' }}</h2>
          <el-tag :type="asgStatusTag(asg.status)" effect="light">{{ asgStatusLabel(asg.status) }}</el-tag>
        </div>
        <p style="margin-left:38px">{{ asg.courseName }} · {{ asg.teachClassName }} · 任课教师 {{ asg.teacherName }}</p>
      </div>
      <div class="actions">
        <template v-if="canManage">
          <el-button v-if="asg.status === 'DRAFT'" @click="$router.push(`/teacher/assignments/${asg.id}/edit`)"><el-icon><Edit /></el-icon>&nbsp;编辑</el-button>
          <el-button v-if="asg.status === 'DRAFT'" type="success" @click="publish"><el-icon><Promotion /></el-icon>&nbsp;发布作业</el-button>
          <el-button v-if="asg.status === 'PUBLISHED'" type="warning" plain @click="close"><el-icon><CircleClose /></el-icon>&nbsp;提前截止</el-button>
        </template>
        <el-button @click="exportCsv"><el-icon><Download /></el-icon>&nbsp;导出成绩 CSV</el-button>
        <el-button v-if="asg.status !== 'DRAFT'" type="primary" @click="$router.push({ path: '/teacher/grading', query: { assignmentId: asg.id } })"><el-icon><EditPen /></el-icon>&nbsp;进入批改</el-button>
      </div>
    </div>

    <!-- 概览 -->
    <div class="grid grid-4">
      <div class="stat-card">
        <div class="icon-wrap"><el-icon><UserFilled /></el-icon></div>
        <div><div class="stat-val">{{ asg.studentCount ?? 0 }}</div><div class="stat-label">应参加学生</div></div>
      </div>
      <div class="stat-card blue">
        <div class="icon-wrap"><el-icon><DocumentChecked /></el-icon></div>
        <div><div class="stat-val">{{ asg.submittedCount ?? 0 }}</div><div class="stat-label">已提交（含已批改 {{ asg.gradedCount ?? 0 }}）</div></div>
      </div>
      <div class="stat-card amber">
        <div class="icon-wrap"><el-icon><EditPen /></el-icon></div>
        <div><div class="stat-val">{{ asg.pendingCount ?? 0 }}</div><div class="stat-label">待批改</div></div>
      </div>
      <div class="stat-card mint">
        <div class="icon-wrap"><el-icon><Medal /></el-icon></div>
        <div><div class="stat-val">{{ asg.totalScore ?? 0 }}</div><div class="stat-label">作业满分（{{ asg.questionCount }} 题）</div></div>
      </div>
    </div>

    <div class="grid" style="grid-template-columns: 1.5fr 1fr;">
      <div class="app-card">
        <div class="card-title"><h3>作业说明</h3></div>
        <p style="margin:0;line-height:1.8;color:#475569;white-space:pre-wrap;">{{ asg.description || '暂无说明' }}</p>
        <div class="info-grid">
          <div><span class="muted">开始时间</span><b>{{ fmtDateTime(asg.startTime, true) }}</b></div>
          <div><span class="muted">截止时间</span><b>{{ fmtDateTime(asg.deadline, true) }}</b></div>
          <div><span class="muted">迟交规则</span><b>{{ asg.allowLate ? `允许迟交，扣 ${asg.latePenalty}%` : '不允许迟交' }}</b></div>
          <div><span class="muted">发布时间</span><b>{{ fmtDateTime(asg.publishedAt, true) }}</b></div>
        </div>
      </div>
      <div class="app-card">
        <div class="card-title"><h3>提交状态分布</h3></div>
        <ChartPanel :option="statusOption" :height="190" />
      </div>
    </div>

    <div class="app-card">
      <el-tabs v-model="tab">
        <el-tab-pane :label="`学生提交（${submissions.length}）`" name="submissions">
          <div class="toolbar">
            <el-radio-group v-model="filter.status" @change="loadSubmissions">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="SUBMITTED">待批改</el-radio-button>
              <el-radio-button value="GRADED">已批改</el-radio-button>
              <el-radio-button value="DRAFT">草稿</el-radio-button>
            </el-radio-group>
            <el-input v-model.trim="filter.keyword" placeholder="姓名 / 学号" clearable style="width:200px" @keyup.enter="loadSubmissions" @clear="loadSubmissions">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
          </div>
          <div class="table-scroll">
            <el-table :data="submissions" stripe>
              <el-table-column label="学生" min-width="140">
                <template #default="{ row }">
                  <b>{{ row.studentName }}</b>
                  <div class="small muted">{{ row.studentNo }} · {{ row.className }}</div>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="96" align="center">
                <template #default="{ row }"><el-tag :type="SUB_STATUS_TAG[row.status]" effect="light" size="small">{{ SUB_STATUS_LABEL[row.status] }}</el-tag></template>
              </el-table-column>
              <el-table-column label="客观题" width="90" align="center">
                <template #default="{ row }">{{ row.objectiveScore ?? '—' }}</template>
              </el-table-column>
              <el-table-column label="主观题" width="90" align="center">
                <template #default="{ row }">{{ row.status === 'GRADED' ? (row.subjectiveScore ?? 0) : '—' }}</template>
              </el-table-column>
              <el-table-column label="总分" width="100" align="center">
                <template #default="{ row }">
                  <b v-if="row.status === 'GRADED'" class="strong" style="color:#4338ca">{{ row.totalScore }}</b>
                  <span v-else class="muted">—</span>
                </template>
              </el-table-column>
              <el-table-column label="迟交" width="80" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.isLate" type="danger" size="small" effect="light">迟交</el-tag>
                  <span v-else class="muted small">否</span>
                </template>
              </el-table-column>
              <el-table-column label="提交时间" width="150">
                <template #default="{ row }">{{ fmtDateTime(row.submittedAt) }}</template>
              </el-table-column>
              <el-table-column label="批改时间" width="150">
                <template #default="{ row }">{{ fmtDateTime(row.gradedAt) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="110" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click="$router.push(`/teacher/submissions/${row.id}`)">
                    {{ row.status === 'GRADED' ? '查看/复核' : '去批改' }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <el-empty v-if="!submissions.length && !subLoading" description="暂无提交记录" :image-size="80" />
        </el-tab-pane>

        <el-tab-pane :label="`题目列表（${questions.length}）`" name="questions">
          <div v-for="(q, idx) in questions" :key="q.id" class="question-card">
            <div class="q-head">
              <span class="q-index">Q{{ idx + 1 }}</span>
              <el-tag :type="TYPE_TAG[q.type]" size="small" effect="light">{{ TYPE_LABEL[q.type] }}</el-tag>
              <el-tag :type="DIFF_TAG[q.difficulty]" size="small" effect="plain">{{ DIFF_LABEL[q.difficulty] }}</el-tag>
              <el-tag size="small" effect="plain" type="info">{{ q.knowledgePointName }}</el-tag>
              <span class="small" style="margin-left:auto;color:#4338ca;font-weight:700;">{{ q.score }} 分</span>
            </div>
            <div class="q-stem">{{ q.stem }}</div>
            <div v-if="parseOptions(q.optionsJson).length" class="q-options">
              <div v-for="o in parseOptions(q.optionsJson)" :key="o.key" class="q-option" :class="{ correct: isCorrectOption(q, o.key) }">
                <span class="opt-key">{{ o.key }}</span><span>{{ o.text }}</span>
              </div>
            </div>
            <div class="answer-box mint"><span class="lbl">参考答案：</span>{{ q.type === 'JUDGE' ? answerDisplay('JUDGE', q.answer) : (q.answer || '见解析') }}</div>
            <div v-if="q.analysis" class="analysis-box"><b>解析：</b>{{ q.analysis }}</div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="逐题分析" name="analysis">
          <div v-if="qStats.length">
            <div class="grid grid-2">
              <div>
                <ChartPanel :option="qRateOption" :height="Math.max(240, qStats.length * 46)" />
              </div>
              <div class="table-scroll">
                <el-table :data="qStats" size="small" stripe>
                  <el-table-column type="index" label="#" width="46" align="center" />
                  <el-table-column label="题目" min-width="180">
                    <template #default="{ row }">
                      <div class="small" style="line-height:1.5">{{ row.stem }}</div>
                      <span class="small muted">{{ row.knowledgePointName }} · {{ TYPE_LABEL[row.type] }} · {{ row.maxScore }} 分</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="avgRate" label="平均得分率" width="100" align="center">
                    <template #default="{ row }"><b :style="{ color: rateColor(row.avgRate) }">{{ row.avgRate }}%</b></template>
                  </el-table-column>
                  <el-table-column prop="wrongCount" label="错题人次" width="86" align="center" />
                  <el-table-column prop="answeredCount" label="作答人数" width="86" align="center" />
                </el-table>
              </div>
            </div>
            <p class="small muted mt-12">说明：客观题按是否正确统计错题人次；主观题按是否得分低于满分统计未得满分人次。数据仅统计已批改的提交。</p>
          </div>
          <el-empty v-else description="暂无已批改数据，完成批改后可查看逐题分析" :image-size="80" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAssignment, listSubmissions, getAssignmentQuestionStats, publishAssignment, closeAssignment, exportSubmissions,
} from '../../api'
import { useUserStore } from '../../store/user'
import {
  fmtDateTime, asgStatusLabel, asgStatusTag, TYPE_LABEL, TYPE_TAG, DIFF_LABEL, DIFF_TAG,
  SUB_STATUS_LABEL, SUB_STATUS_TAG, parseOptions, answerDisplay, rateColor, downloadBlob,
} from '../../utils/format'
import ChartPanel from '../../components/ChartPanel.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const canManage = computed(() => ['TEACHER', 'ADMIN'].includes(store.role))
const assignmentId = computed(() => Number(route.params.id))

const loading = ref(true)
const subLoading = ref(false)
const asg = ref({})
const questions = ref([])
const submissions = ref([])
const qStats = ref([])
const tab = ref('submissions')
const filter = reactive({ status: '', keyword: '' })

function isCorrectOption(q, key) {
  if (!q?.answer) return false
  return q.type === 'MULTIPLE' ? q.answer.includes(key) : q.answer === key
}

const statusOption = computed(() => {
  const total = asg.value.studentCount || 0
  const graded = asg.value.gradedCount || 0
  const pending = asg.value.pendingCount || 0
  const submitted = Math.max(0, (asg.value.submittedCount || 0) - graded - pending)
  const notSubmitted = Math.max(0, total - graded - pending - submitted)
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 人（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#64748b', fontSize: 11 } },
    series: [{
      type: 'pie', radius: ['48%', '74%'], center: ['50%', '44%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      data: [
        { name: '已批改', value: graded, itemStyle: { color: '#10b981' } },
        { name: '待批改', value: pending, itemStyle: { color: '#f59e0b' } },
        { name: '已提交', value: submitted, itemStyle: { color: '#4f46e5' } },
        { name: '未提交', value: notSubmitted, itemStyle: { color: '#cbd5e1' } },
      ],
    }],
  }
})

const qRateOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (p) => `${p[0].name}<br/>平均得分率：<b>${p[0].value}%</b>` },
  grid: { left: 10, right: 40, top: 10, bottom: 10, containLabel: true },
  xAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#eef2f7' } }, axisLabel: { color: '#94a3b8', formatter: '{value}%' } },
  yAxis: { type: 'category', inverse: true, data: qStats.value.map((s, i) => `Q${i + 1}`), axisLabel: { color: '#475569' }, axisLine: { show: false }, axisTick: { show: false } },
  series: [{
    type: 'bar', barWidth: 16,
    data: qStats.value.map((s) => ({ value: s.avgRate, itemStyle: { color: rateColor(s.avgRate), borderRadius: [0, 8, 8, 0] } })),
    label: { show: true, position: 'right', color: '#475569', fontSize: 11, formatter: '{c}%' },
  }],
}))

async function loadSubmissions() {
  subLoading.value = true
  try {
    const params = { assignmentId: assignmentId.value }
    if (filter.status) params.status = filter.status
    if (filter.keyword) params.keyword = filter.keyword
    submissions.value = await listSubmissions(params)
  } finally {
    subLoading.value = false
  }
}

async function loadAll() {
  loading.value = true
  try {
    const detail = await getAssignment(assignmentId.value)
    asg.value = detail.assignment || {}
    questions.value = detail.questions || []
    await loadSubmissions()
    qStats.value = await getAssignmentQuestionStats(assignmentId.value)
  } finally {
    loading.value = false
  }
}

function publish() {
  ElMessageBox.confirm('发布后学生即可看到并作答，且不能再修改题目与设置。确定发布吗？', '发布作业', { type: 'warning' })
    .then(async () => {
      await publishAssignment(asg.value.id)
      ElMessage.success('发布成功，已通知学生')
      loadAll()
    })
    .catch(() => {})
}

function close() {
  ElMessageBox.confirm('确定提前截止该作业吗？', '截止作业', { type: 'warning' })
    .then(async () => {
      await closeAssignment(asg.value.id)
      ElMessage.success('已截止')
      loadAll()
    })
    .catch(() => {})
}

async function exportCsv() {
  try {
    const res = await exportSubmissions(asg.value.id)
    const blob = new Blob([res.data], { type: 'text/csv;charset=utf-8' })
    downloadBlob(blob, `成绩单_${asg.value.title}_${new Date().toISOString().slice(0, 10)}.csv`)
    ElMessage.success('成绩单已导出（含 BOM，可直接用 Excel 打开）')
  } catch (e) { /* handled */ }
}

onMounted(loadAll)
</script>

<style scoped>
.info-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px 20px; margin-top: 16px; padding-top: 14px; border-top: 1px dashed var(--ch-border); }
.info-grid div { display: flex; flex-direction: column; gap: 4px; font-size: 13px; }
.info-grid b { color: var(--ch-ink); font-weight: 600; }
@media (max-width: 700px) { .info-grid { grid-template-columns: 1fr; } }
</style>