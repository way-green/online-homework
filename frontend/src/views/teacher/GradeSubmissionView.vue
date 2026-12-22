<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="flex items-center gap-8 flex-wrap">
          <el-button circle size="small" @click="$router.back()"><el-icon><ArrowLeft /></el-icon></el-button>
          <h2 style="margin:0">作业批改</h2>
          <el-tag v-if="sub.status" :type="SUB_STATUS_TAG[sub.status]" effect="light">{{ SUB_STATUS_LABEL[sub.status] }}</el-tag>
          <el-tag v-if="sub.isLate" type="danger" effect="light">迟交 · 扣 {{ sub.latePenalty }}%</el-tag>
        </div>
        <p style="margin-left:38px">{{ sub.assignmentTitle }} · {{ sub.courseName }}</p>
      </div>
      <div class="actions">
        <el-button @click="$router.push({ path: '/teacher/assignments/' + sub.assignmentId })"><el-icon><Document /></el-icon>&nbsp;作业详情</el-button>
      </div>
    </div>

    <!-- 学生与成绩概览 -->
    <div class="app-card">
      <div class="overview">
        <div class="stu-block">
          <div class="avatar-lg">{{ (sub.studentName || '?').slice(0, 1) }}</div>
          <div>
            <b style="font-size:17px;color:var(--ch-ink)">{{ sub.studentName }}</b>
            <div class="small muted mt-8">{{ sub.studentNo }} · {{ sub.className }} · {{ sub.teachClassName }}</div>
            <div class="small muted mt-8">提交于 {{ fmtDateTime(sub.submittedAt, true) }}<template v-if="sub.gradedAt"> · 批改于 {{ fmtDateTime(sub.gradedAt, true) }}</template></div>
          </div>
        </div>
        <div class="score-board">
          <div class="score-cell"><span>客观题</span><b>{{ fmtNum(sub.objectiveScore) }}</b></div>
          <div class="score-cell"><span>主观题</span><b>{{ sub.status === 'GRADED' ? fmtNum(sub.subjectiveScore) : fmtNum(localSubjective) }}</b></div>
          <div class="score-cell"><span>原始总分</span><b>{{ fmtNum(rawScore) }}</b></div>
          <div class="score-cell highlight">
            <span>最终成绩{{ sub.isLate ? '（已扣分）' : '' }}</span>
            <b class="score-big" style="font-size:28px">{{ fmtNum(finalScore) }}</b>
            <em>/ {{ sub.assignmentTotalScore }}</em>
          </div>
        </div>
      </div>
    </div>

    <!-- 答题列表 -->
    <div v-for="(ans, idx) in answers" :key="ans.id" class="question-card">
      <div class="q-head">
        <span class="q-index">Q{{ idx + 1 }}</span>
        <el-tag :type="TYPE_TAG[ans.questionType]" size="small" effect="light">{{ TYPE_LABEL[ans.questionType] }}</el-tag>
        <el-tag size="small" effect="plain" type="info">{{ ans.knowledgePointName }}</el-tag>
        <el-tag v-if="isObjective(ans.questionType)" :type="ans.isCorrect ? 'success' : 'danger'" size="small" effect="light">
          {{ ans.isCorrect ? '回答正确' : (ans.score > 0 ? '部分得分' : '回答错误') }}
        </el-tag>
        <span class="small" style="margin-left:auto;color:#4338ca;font-weight:700;">
          {{ isObjective(ans.questionType) ? ans.score : (ans.graded ? ans.score : (ans.score || 0)) }} / {{ ans.maxScore }} 分
        </span>
      </div>

      <div class="q-stem">{{ ans.stem }}</div>

      <!-- 客观题选项 -->
      <div v-if="parseOptions(ans.optionsJson).length" class="q-options">
        <div
          v-for="o in parseOptions(ans.optionsJson)" :key="o.key"
          class="q-option"
          :class="{
            correct: isCorrectChoice(ans, o.key),
            wrong: isWrongChoice(ans, o.key),
          }"
        >
          <span class="opt-key">{{ o.key }}</span>
          <span style="flex:1">{{ o.text }}</span>
          <el-tag v-if="isCorrectChoice(ans, o.key)" type="success" size="small" effect="light">正确答案</el-tag>
          <el-tag v-if="isWrongChoice(ans, o.key)" type="danger" size="small" effect="light">学生选择</el-tag>
        </div>
      </div>

      <!-- 学生作答 -->
      <div v-if="isObjective(ans.questionType)" class="answer-box">
        <span class="lbl">学生答案：</span>{{ answerDisplay(ans.questionType, ans.answerText) }}
        <span style="margin:0 14px;color:#cbd5e1">|</span>
        <span class="lbl">标准答案：</span>{{ answerDisplay(ans.questionType, ans.correctAnswer) }}
        <template v-if="ans.questionType === 'MULTIPLE' && ans.isCorrect === 0 && ans.score > 0">
          <span class="small" style="margin-left:8px;color:#10b981">（漏选，按比例得分）</span>
        </template>
      </div>

      <!-- 主观题作答与评分 -->
      <template v-else>
        <div class="subjective-answer">
          <div class="sa-label"><el-icon><Notebook /></el-icon>学生作答</div>
          <pre>{{ ans.answerText || '（学生未作答）' }}</pre>
        </div>

        <div v-if="ans.questionType !== 'CODE'" class="answer-box mint" style="margin-top:10px;">
          <span class="lbl">参考答案：</span>{{ ans.correctAnswer || '见解析' }}
        </div>
        <div v-else-if="ans.correctAnswer" class="answer-box mint" style="margin-top:10px;">
          <div class="lbl" style="margin-bottom:4px">参考代码 / 思路：</div>
          <pre style="margin:0;white-space:pre-wrap;font-family:'JetBrains Mono',Consolas,monospace;font-size:12.5px;line-height:1.7;">{{ ans.correctAnswer }}</pre>
        </div>

        <div class="grade-box">
          <div class="grade-row">
            <span class="grade-label">评分</span>
            <el-input-number v-model="ans._score" :min="0" :max="ans.maxScore" :step="0.5" :precision="1" :disabled="readonly || sub.status === 'DRAFT'" style="width:150px" />
            <span class="small muted">/ {{ ans.maxScore }} 分</span>
            <span v-if="ans.graded" class="small" style="color:#10b981;margin-left:8px;"><el-icon><CircleCheck /></el-icon> 已评分</span>
            <span v-else class="small" style="color:#f59e0b;margin-left:8px;"><el-icon><Clock /></el-icon> 未评分</span>
          </div>
          <div class="grade-row" style="align-items:flex-start">
            <span class="grade-label" style="padding-top:8px">评语</span>
            <el-input v-model="ans._comment" type="textarea" :rows="2" placeholder="针对本题的评语（可选），学生可在成绩详情中看到" :disabled="readonly || sub.status === 'DRAFT'" style="flex:1" />
          </div>
        </div>
        <div v-if="ans.analysis" class="analysis-box"><b>解析与评分要点：</b>{{ ans.analysis }}</div>
      </template>
    </div>

    <!-- 总评与操作 -->
    <div class="app-card">
      <div class="card-title"><h3>教师总评</h3></div>
      <el-input
        v-model="teacherComment"
        type="textarea"
        :rows="3"
        placeholder="给学生整份作业的评语，例如：整体完成度不错，注意简答题的要点表述。"
        :disabled="readonly"
      />
      <div v-if="sub.status !== 'DRAFT'" class="flex justify-between items-center flex-wrap gap-12 mt-16">
        <span class="small muted">
          {{ sub.status === 'SUBMITTED' ? '「暂存批改」不会通知学生，可稍后继续；「完成批改」需所有主观题均已评分，完成后将自动重算总分并通知学生。' : '修改评分并保存后，系统会自动重算总分、写入变更日志并通知学生。' }}
        </span>
        <div class="flex gap-8">
          <el-button v-if="sub.status === 'SUBMITTED'" :loading="saving" @click="saveGrade(false)"><el-icon><FolderChecked /></el-icon>&nbsp;暂存批改</el-button>
          <el-button type="primary" :loading="saving" @click="saveGrade(true)"><el-icon><CircleCheckFilled /></el-icon>&nbsp;{{ sub.status === 'SUBMITTED' ? '完成批改并通知学生' : '保存复核修改' }}</el-button>
        </div>
      </div>
    </div>

    <!-- 成绩变更日志 -->
    <div v-if="logs && logs.length" class="app-card">
      <div class="card-title"><h3>成绩变更记录</h3><span class="small muted">共 {{ logs.length }} 条</span></div>
      <div class="log-item" v-for="log in logs" :key="log.id">
        <div class="log-dot" :class="log.changeType.toLowerCase()"></div>
        <div style="flex:1">
          <div class="flex items-center gap-8 flex-wrap">
            <el-tag size="small" :type="logTag(log.changeType)" effect="light">{{ logLabel(log.changeType) }}</el-tag>
            <span class="small muted">{{ fmtDateTime(log.createdAt, true) }} · {{ log.operatorName }}</span>
          </div>
          <div class="small" style="margin:6px 0;color:#475569">{{ log.reason }}</div>
          <div class="small muted">分数：{{ log.oldScore === null || log.oldScore === undefined ? '—' : log.oldScore }} → <b style="color:#4338ca">{{ log.newScore }}</b></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSubmission, gradeSubmission } from '../../api'
import { fmtDateTime, TYPE_LABEL, TYPE_TAG, SUB_STATUS_LABEL, SUB_STATUS_TAG, parseOptions, answerDisplay } from '../../utils/format'

const route = useRoute()
const loading = ref(true)
const saving = ref(false)
const sub = reactive({})
const answers = ref([])
const logs = ref([])
const teacherComment = ref('')

const isObjective = (t) => ['SINGLE', 'MULTIPLE', 'JUDGE'].includes(t)
const readonly = computed(() => sub.status === 'DRAFT')

function normAnswer(type, raw) {
  if (raw === null || raw === undefined) return ''
  const s = String(raw).trim().toUpperCase()
  if (type === 'MULTIPLE') return [...new Set(s.split('').filter((c) => c >= 'A' && c <= 'Z'))].sort().join('')
  return s
}
function isCorrectChoice(ans, key) {
  const std = normAnswer(ans.questionType, ans.correctAnswer)
  return ans.questionType === 'MULTIPLE' ? std.includes(key) : std === key
}
function isWrongChoice(ans, key) {
  if (ans.questionType === 'MULTIPLE') return false
  const stu = normAnswer(ans.questionType, ans.answerText)
  return stu === key && !isCorrectChoice(ans, key)
}

const localSubjective = computed(() => answers.value.filter((a) => !isObjective(a.questionType)).reduce((s, a) => s + (Number(a._score) || 0), 0))
const rawScore = computed(() => Math.round(((Number(sub.objectiveScore) || 0) + localSubjective.value) * 10) / 10)
const finalScore = computed(() => {
  const raw = rawScore.value
  const v = sub.isLate ? raw * (100 - (sub.latePenalty || 0)) / 100 : raw
  return Math.round(v * 10) / 10
})

function fmtNum(v) {
  if (v === null || v === undefined || v === '') return '—'
  return Number(v).toFixed(1)
}

const logLabel = (t) => ({ MANUAL: '教师批改', REGRADE: '复核改分', APPEAL: '申诉改分', AUTO: '自动判分' }[t] || t)
const logTag = (t) => ({ MANUAL: 'primary', REGRADE: 'warning', APPEAL: 'success', AUTO: 'info' }[t] || 'info')

async function load() {
  loading.value = true
  try {
    const data = await getSubmission(route.params.id)
    Object.assign(sub, data.submission || {})
    teacherComment.value = sub.teacherComment || ''
    logs.value = data.logs || []
    answers.value = (data.answers || []).map((a) => ({
      ...a,
      _score: isObjective(a.questionType) ? Number(a.score) : (a.graded ? Number(a.score) : null),
      _comment: a.comment || '',
    }))
  } finally {
    loading.value = false
  }
}

async function saveGrade(finish) {
  const subjective = answers.value.filter((a) => !isObjective(a.questionType))
  const items = []
  if (finish) {
    const missing = subjective.find((a) => a._score === null || a._score === undefined)
    if (missing) { ElMessage.warning('仍有主观题未评分，请为每道主观题打分后再完成批改'); return }
    for (const a of subjective) items.push({ answerId: a.id, score: a._score, comment: a._comment })
  } else {
    for (const a of subjective) {
      if (a._score !== null && a._score !== undefined) items.push({ answerId: a.id, score: a._score, comment: a._comment })
    }
  }
  if (finish && sub.status === 'GRADED') {
    try {
      await ElMessageBox.confirm('保存后将重算总分、写入复核日志并通知学生，确定提交吗？', '复核修改', { type: 'warning', confirmButtonText: '保存修改' })
    } catch (e) { return }
  }
  saving.value = true
  try {
    await gradeSubmission(sub.id, { teacherComment: teacherComment.value, finish, answers: items })
    ElMessage.success(finish ? (sub.status === 'SUBMITTED' ? '批改完成，已通知学生' : '复核修改已保存') : '已暂存批改结果')
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.overview { display: flex; justify-content: space-between; align-items: center; gap: 20px; flex-wrap: wrap; }
.stu-block { display: flex; align-items: center; gap: 14px; }
.avatar-lg {
  width: 54px; height: 54px; border-radius: 16px; font-size: 22px; font-weight: 800; color: #fff;
  background: linear-gradient(135deg, #4f46e5, #7c3aed); display: flex; align-items: center; justify-content: center;
  box-shadow: 0 8px 18px rgba(79, 70, 229, 0.3);
}
.score-board { display: flex; gap: 10px; flex-wrap: wrap; }
.score-cell {
  min-width: 104px; padding: 10px 14px; border-radius: 14px; background: #f8f9fd; border: 1px solid #eef1f7;
  display: flex; flex-direction: column; gap: 3px; align-items: center;
}
.score-cell span { font-size: 11.5px; color: var(--ch-text-3); }
.score-cell b { font-size: 20px; color: var(--ch-ink); }
.score-cell em { font-style: normal; font-size: 12px; color: var(--ch-text-3); }
.score-cell.highlight { background: linear-gradient(135deg, #eef2ff, #ecfdf5); border-color: #c7d2fe; min-width: 150px; }

.subjective-answer { margin-top: 12px; border-radius: 14px; border: 1px solid var(--ch-border); overflow: hidden; }
.sa-label { display: flex; align-items: center; gap: 6px; padding: 8px 14px; background: #f8f9fd; font-size: 12.5px; font-weight: 700; color: #475569; border-bottom: 1px solid var(--ch-border); }
.subjective-answer pre {
  margin: 0; padding: 14px; font-family: 'JetBrains Mono', 'Cascadia Code', Consolas, 'Microsoft YaHei', monospace;
  font-size: 13.5px; line-height: 1.8; white-space: pre-wrap; word-break: break-word; color: #1e293b; background: #fff;
}
.grade-box { margin-top: 12px; border-radius: 14px; padding: 14px; background: #f5f7ff; border: 1px solid #e0e7ff; display: flex; flex-direction: column; gap: 12px; }
.grade-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.grade-label { font-size: 13px; font-weight: 700; color: #4338ca; width: 40px; }

.log-item { display: flex; gap: 12px; padding: 12px 0; border-bottom: 1px dashed var(--ch-border); }
.log-item:last-child { border-bottom: none; }
.log-dot { width: 10px; height: 10px; border-radius: 50%; margin-top: 6px; background: #6366f1; flex-shrink: 0; }
.log-dot.regrade { background: #f59e0b; }
.log-dot.appeal { background: #10b981; }
</style>