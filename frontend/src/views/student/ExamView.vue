<template>
  <div class="page" v-loading="loading">
    <!-- 顶部标题 -->
    <div class="page-head">
      <div>
        <div class="flex items-center gap-8 flex-wrap">
          <el-button circle size="small" @click="$router.push('/student/assignments')"><el-icon><ArrowLeft /></el-icon></el-button>
          <h2 style="margin:0">{{ asg.title || '作业详情' }}</h2>
          <el-tag v-if="asg.id" :type="statusTag" effect="light">{{ statusLabel }}</el-tag>
          <el-tag v-if="asg.allowLate" type="warning" size="small" effect="plain">允许迟交 · 扣 {{ asg.latePenalty }}%</el-tag>
        </div>
        <p style="margin-left:38px">{{ asg.courseName }}（{{ asg.courseCode }}） · {{ asg.teacherName }}老师 · {{ asg.questionCount }} 题 · 满分 {{ asg.totalScore }} 分</p>
      </div>
      <div class="actions" v-if="mode === 'answer'">
        <div class="countdown" :class="{ danger: remainSec <= 0 || remainSec < 3600, warn: remainSec > 0 && remainSec < 86400 }">
          <el-icon><Timer /></el-icon>
          <span v-if="remainSec > 0">距截止 {{ fmtSeconds(remainSec) }}</span>
          <span v-else-if="asg.allowLate">已超过截止时间，仍可提交（将扣 {{ asg.latePenalty }}%）</span>
          <span v-else>已超过截止时间，无法提交</span>
        </div>
      </div>
    </div>

    <!-- ============ 模式：未开始 ============ -->
    <div v-if="mode === 'locked' && !loading" class="app-card">
      <el-result icon="info" title="作业尚未开始" :sub-title="`本作业将于 ${fmtDateTime(asg.startTime, true)} 开放作答，请稍后再来。`">
        <template #extra><el-button type="primary" round @click="$router.push('/student/assignments')">返回我的作业</el-button></template>
      </el-result>
    </div>

    <!-- ============ 模式：作答中（含草稿） ============ -->
    <template v-if="mode === 'answer'">
      <div class="app-card tight answer-bar">
        <div class="flex items-center gap-12 flex-wrap">
          <div class="progress-text">已作答 <b>{{ answeredCount }}</b> / {{ questions.length }} 题</div>
          <el-progress :percentage="questions.length ? Math.round(answeredCount * 100 / questions.length) : 0" :stroke-width="8" color="#4f46e5" style="flex:1;min-width:140px" :show-text="false" />
          <span class="small muted">开始 {{ fmtDateTime(asg.startTime) }} · 截止 {{ fmtDateTime(asg.deadline, true) }}</span>
        </div>
        <div class="flex gap-8">
          <el-button :loading="savingDraft" @click="saveDraft(true)"><el-icon><FolderChecked /></el-icon>&nbsp;保存草稿</el-button>
          <el-button type="primary" :loading="submitting" :disabled="blocked" @click="submit"><el-icon><Promotion /></el-icon>&nbsp;提交作业</el-button>
        </div>
      </div>

      <div class="app-card tight" v-if="asg.description">
        <div class="flex items-start gap-8">
          <el-icon style="color:#4f46e5;margin-top:3px"><InfoFilled /></el-icon>
          <div style="line-height:1.8;color:#475569;white-space:pre-wrap">{{ asg.description }}</div>
        </div>
      </div>

      <div v-for="(q, idx) in questions" :key="q.id" class="question-card" :id="`q-${q.id}`">
        <div class="q-head">
          <span class="q-index">Q{{ idx + 1 }}</span>
          <el-tag :type="TYPE_TAG[q.type]" size="small" effect="light">{{ TYPE_LABEL[q.type] }}</el-tag>
          <el-tag v-if="q.type === 'CODE' && q.language" size="small" effect="plain">{{ q.language }}</el-tag>
          <el-tag size="small" effect="plain" type="info">{{ q.knowledgePointName }}</el-tag>
          <span class="small" style="margin-left:auto;color:#4338ca;font-weight:700;">{{ q.score }} 分</span>
        </div>
        <div class="q-stem">{{ q.stem }}</div>

        <!-- 单选题 -->
        <div v-if="q.type === 'SINGLE'" class="q-options">
          <div v-for="o in parseOptions(q.optionsJson)" :key="o.key" class="q-option clickable" :class="{ selected: answers[q.id] === o.key }" @click="pickSingle(q, o.key)">
            <span class="opt-key">{{ o.key }}</span><span>{{ o.text }}</span>
          </div>
        </div>

        <!-- 多选题 -->
        <div v-else-if="q.type === 'MULTIPLE'" class="q-options">
          <div v-for="o in parseOptions(q.optionsJson)" :key="o.key" class="q-option clickable" :class="{ selected: multiSelected(q.id).includes(o.key) }" @click="toggleMultiple(q, o.key)">
            <span class="opt-key">{{ o.key }}</span><span style="flex:1">{{ o.text }}</span>
            <el-icon v-if="multiSelected(q.id).includes(o.key)" style="color:#4f46e5"><CircleCheckFilled /></el-icon>
          </div>
          <div class="small muted">多选题：全部选对得满分，漏选按比例得分，错选不得分。</div>
        </div>

        <!-- 判断题 -->
        <div v-else-if="q.type === 'JUDGE'" class="q-options judge-row">
          <div class="q-option clickable" :class="{ selected: answers[q.id] === 'T' }" @click="answers[q.id] = 'T'">
            <span class="opt-key"><el-icon><Check /></el-icon></span><span>正确（T）</span>
          </div>
          <div class="q-option clickable" :class="{ selected: answers[q.id] === 'F' }" @click="answers[q.id] = 'F'">
            <span class="opt-key"><el-icon><Close /></el-icon></span><span>错误（F）</span>
          </div>
        </div>

        <!-- 简答题 -->
        <div v-else-if="q.type === 'SHORT'" class="mt-12">
          <el-input v-model="answers[q.id]" type="textarea" :rows="5" placeholder="请在此输入你的答案（支持多行）" maxlength="2000" show-word-limit />
        </div>

        <!-- 编程题 -->
        <div v-else-if="q.type === 'CODE'" class="mt-12">
          <el-input v-model="answers[q.id]" type="textarea" :rows="12" :placeholder="`请在此编写 ${q.language || ''} 代码或解题步骤`" class="code-input" maxlength="5000" show-word-limit />
        </div>
      </div>

      <div class="app-card tight answer-bar bottom">
        <span class="small muted">提交后客观题将自动判分，主观题由教师批改；提交后不可修改，请确认后再提交。</span>
        <div class="flex gap-8">
          <el-button :loading="savingDraft" @click="saveDraft(true)">保存草稿</el-button>
          <el-button type="primary" :loading="submitting" :disabled="blocked" @click="submit">提交作业</el-button>
        </div>
      </div>
    </template>

    <!-- ============ 模式：已提交，待批改 ============ -->
    <template v-if="mode === 'submitted'">
      <div class="app-card submitted-banner">
        <div class="sb-icon"><el-icon><CircleCheckFilled /></el-icon></div>
        <div>
          <h3>作业已提交，等待老师批改</h3>
          <p>提交时间：{{ fmtDateTime(sub.submittedAt, true) }}<template v-if="sub.isLate">（迟交，将按比例扣分）</template>。客观题已自动判分，主观题需要老师人工批改，批改完成后会发送通知，届时可查看成绩、答案与解析。</p>
        </div>
        <el-button round @click="$router.push('/student/assignments')">返回我的作业</el-button>
      </div>

      <div v-for="(q, idx) in questions" :key="q.id" class="question-card">
        <div class="q-head">
          <span class="q-index">Q{{ idx + 1 }}</span>
          <el-tag :type="TYPE_TAG[q.type]" size="small" effect="light">{{ TYPE_LABEL[q.type] }}</el-tag>
          <el-tag size="small" effect="plain" type="info">{{ q.knowledgePointName }}</el-tag>
          <span class="small" style="margin-left:auto;color:#4338ca;font-weight:700;">{{ q.score }} 分</span>
        </div>
        <div class="q-stem">{{ q.stem }}</div>
        <div v-if="parseOptions(q.optionsJson).length" class="q-options">
          <div v-for="o in parseOptions(q.optionsJson)" :key="o.key" class="q-option" :class="{ selected: isChosen(q, o.key) }">
            <span class="opt-key">{{ o.key }}</span><span style="flex:1">{{ o.text }}</span>
            <el-tag v-if="isChosen(q, o.key)" type="primary" size="small" effect="light">我的选择</el-tag>
          </div>
        </div>
        <div v-if="q.type === 'SHORT' || q.type === 'CODE'" class="subjective-answer mt-12">
          <div class="sa-label"><el-icon><Notebook /></el-icon>我的作答</div>
          <pre>{{ answerText(q.id) || '（未作答）' }}</pre>
        </div>
        <div v-else class="answer-box"><span class="lbl">我的答案：</span>{{ answerDisplay(q.type, answerText(q.id)) }}</div>
      </div>
    </template>

    <!-- ============ 模式：已批改（结果与复盘） ============ -->
    <template v-if="mode === 'graded'">
      <div class="app-card result-card">
        <div class="result-left">
          <div class="small muted">最终成绩</div>
          <div class="result-score">{{ sub.totalScore }}<span>/ {{ sub.assignmentTotalScore }}</span></div>
          <div class="flex items-center gap-8 flex-wrap mt-8">
            <el-tag type="success" effect="light" round>得分率 {{ rate }}%</el-tag>
            <el-tag v-if="sub.isLate" type="danger" effect="light" round>迟交 · 扣 {{ sub.latePenalty }}%</el-tag>
            <el-tag v-if="sub.myRank" type="primary" effect="light" round>班级排名 {{ sub.myRank }}</el-tag>
          </div>
        </div>
        <div class="result-mid">
          <div class="rm-cell"><span>客观题</span><b>{{ sub.objectiveScore }}</b></div>
          <div class="rm-cell"><span>主观题</span><b>{{ sub.subjectiveScore }}</b></div>
          <div class="rm-cell"><span>原始总分</span><b>{{ sub.rawScore }}</b></div>
          <div class="rm-cell"><span>批改时间</span><b class="small">{{ fmtDateTime(sub.gradedAt) }}</b></div>
        </div>
        <div class="result-comment">
          <div class="small muted" style="margin-bottom:6px;"><el-icon><ChatLineRound /></el-icon> 老师评语</div>
          <div class="comment-text">{{ sub.teacherComment || '老师没有留下总评语，具体可查看每道题的评语。' }}</div>
        </div>
      </div>

      <div class="app-card tight">
        <div class="flex items-center justify-between flex-wrap gap-8">
          <div class="strong">答题解析（{{ resultAnswers.length }} 题）</div>
          <div class="small muted">答错的客观题已自动归入 <router-link to="/student/wrongbook" style="color:#4f46e5;font-weight:600">错题本 →</router-link></div>
        </div>
      </div>

      <div v-for="(ans, idx) in resultAnswers" :key="ans.id" class="question-card">
        <div class="q-head">
          <span class="q-index">Q{{ idx + 1 }}</span>
          <el-tag :type="TYPE_TAG[ans.questionType]" size="small" effect="light">{{ TYPE_LABEL[ans.questionType] }}</el-tag>
          <el-tag size="small" effect="plain" type="info">{{ ans.knowledgePointName }}</el-tag>
          <el-tag v-if="isObjective(ans.questionType)" :type="ans.isCorrect ? 'success' : 'danger'" size="small" effect="light">
            {{ ans.isCorrect ? '正确' : (ans.score > 0 ? '部分得分' : '错误') }}
          </el-tag>
          <el-tag v-else :type="ans.score >= ans.maxScore ? 'success' : (ans.score >= ans.maxScore * 0.6 ? 'warning' : 'danger')" size="small" effect="light">
            {{ ans.score >= ans.maxScore ? '满分' : (ans.score >= ans.maxScore * 0.6 ? '部分得分' : '得分较低') }}
          </el-tag>
          <span class="small" style="margin-left:auto;color:#4338ca;font-weight:700;">{{ ans.score }} / {{ ans.maxScore }} 分</span>
        </div>
        <div class="q-stem">{{ ans.stem }}</div>

        <div v-if="parseOptions(ans.optionsJson).length" class="q-options">
          <div
            v-for="o in parseOptions(ans.optionsJson)" :key="o.key" class="q-option"
            :class="{ correct: isCorrectOption(ans, o.key), wrong: isWrongOption(ans, o.key) }"
          >
            <span class="opt-key">{{ o.key }}</span>
            <span style="flex:1">{{ o.text }}</span>
            <el-tag v-if="isCorrectOption(ans, o.key)" type="success" size="small" effect="light">正确答案</el-tag>
            <el-tag v-if="isWrongOption(ans, o.key)" type="danger" size="small" effect="light">我的选择</el-tag>
          </div>
        </div>

        <!-- 客观题作答 -->
        <template v-if="isObjective(ans.questionType)">
          <div class="answer-box">
            <span class="lbl">我的答案：</span>{{ answerDisplay(ans.questionType, ans.answerText) }}
            <span style="margin:0 14px;color:#cbd5e1">|</span>
            <span class="lbl">正确答案：</span>{{ answerDisplay(ans.questionType, ans.correctAnswer) }}
            <template v-if="ans.questionType === 'MULTIPLE' && ans.isCorrect === 0 && ans.score > 0">
              <span class="small" style="margin-left:8px;color:#059669">（漏选按比例得分）</span>
            </template>
          </div>
        </template>

        <!-- 主观题作答 -->
        <template v-else>
          <div class="subjective-answer" :class="{ dim: ans.score === 0 }">
            <div class="sa-label"><el-icon><Notebook /></el-icon>我的作答</div>
            <pre>{{ ans.answerText || '（未作答）' }}</pre>
          </div>
          <div class="answer-box mint">
            <div class="lbl" style="margin-bottom:4px">参考答案：</div>
            <pre style="margin:0;white-space:pre-wrap;font-family:inherit;font-size:13.5px;line-height:1.8;">{{ ans.correctAnswer || '见解析' }}</pre>
          </div>
          <div v-if="ans.comment" class="answer-box" style="border-style:solid;background:#f5f3ff;border-color:#ddd6fe">
            <span class="lbl">老师评语：</span>{{ ans.comment }}
          </div>
          <div v-if="ans.analysis" class="analysis-box"><b>解析与评分要点：</b>{{ ans.analysis }}</div>
          <div class="flex justify-end mt-12" v-if="!hasPendingAppeal(ans)">
            <el-button size="small" round @click="openAppeal(ans)"><el-icon><ChatDotSquare /></el-icon>&nbsp;对本题评分申请复核</el-button>
          </div>
          <div v-else class="small mt-12" style="text-align:right;color:#d97706"><el-icon><Clock /></el-icon> 已对本题提交复核申请，等待老师处理</div>
        </template>

        <div v-if="isObjective(ans.questionType) && ans.analysis" class="analysis-box"><b>解析：</b>{{ ans.analysis }}</div>
      </div>
    </template>

    <!-- ============ 模式：已截止 / 未提交 ============ -->
    <div v-if="mode === 'closed'" class="app-card">
      <el-result icon="warning" title="作业已截止" sub-title="你在截止时间前没有提交该作业，且该作业不允许迟交，无法再作答。如有特殊情况请联系任课老师。">
        <template #extra><el-button type="primary" round @click="$router.push('/student/assignments')">返回我的作业</el-button></template>
      </el-result>
    </div>

    <!-- 申诉弹窗 -->
    <el-dialog v-model="appealVisible" title="申请成绩复核" width="520px" :close-on-click-modal="false">
      <div v-if="appealTarget" class="appeal-target">
        <div class="small muted">题目</div>
        <div class="mt-8" style="line-height:1.7;color:var(--ch-ink)">{{ appealTarget.stem }}</div>
        <div class="small mt-8" style="color:#4338ca">当前评分：<b>{{ appealTarget.score }}</b> / {{ appealTarget.maxScore }} 分</div>
      </div>
      <el-form ref="appealFormRef" :model="appealForm" :rules="appealRules" label-position="top" class="mt-12">
        <el-form-item label="申诉理由" prop="reason">
          <el-input v-model="appealForm.reason" type="textarea" :rows="4" placeholder="请具体说明你认为评分有误或需要复核的地方（最多 500 字）" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appealVisible = false">取消</el-button>
        <el-button type="primary" :loading="appealSaving" @click="submitAppeal">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getStudentAssignment, saveDraft as saveDraftApi, submitAssignment, createAppeal } from '../../api'
import {
  fmtDateTime, fmtSeconds, TYPE_LABEL, TYPE_TAG, parseOptions, answerDisplay, studentStatusInfo, rateColor,
} from '../../utils/format'

const route = useRoute()
const router = useRouter()
const assignmentId = computed(() => Number(route.params.id))

const loading = ref(true)
const asg = ref({})
const questions = ref([])
const submission = ref(null)
const submitAnswers = ref([])
const serverOffset = ref(0)
const nowTick = ref(Date.now())
const answers = reactive({})

const savingDraft = ref(false)
const submitting = ref(false)
let timer = null

const sub = computed(() => ({ ...(submission.value || {}), myRank: asg.value.myRank }))
const mode = computed(() => {
  if (!asg.value.id) return 'locked'
  const ds = asg.value.displayStatus
  if (ds === 'GRADED') return 'graded'
  if (ds === 'SUBMITTED') return 'submitted'
  if (ds === 'UPCOMING') return 'locked'
  if (ds === 'CLOSED' || ds === 'EXPIRED') return 'closed'
  return 'answer'
})

const statusInfo = computed(() => {
  if (mode.value === 'graded') return { label: '已批改', tag: 'success' }
  if (mode.value === 'submitted') return { label: '待批改', tag: 'primary' }
  if (mode.value === 'locked') return { label: '未开始', tag: 'info' }
  if (mode.value === 'closed') return { label: '已截止', tag: 'info' }
  return asg.value.submissionStatus === 'DRAFT' ? { label: '草稿中', tag: 'info' } : { label: '作答中', tag: 'warning' }
})
const statusLabel = computed(() => statusInfo.value.label)
const statusTag = computed(() => statusInfo.value.tag)

const deadlineMs = computed(() => asg.value.deadline ? new Date(asg.value.deadline).getTime() : 0)
const remainSec = computed(() => Math.floor((deadlineMs.value - (nowTick.value + serverOffset.value)) / 1000))
const blocked = computed(() => remainSec.value <= 0 && !asg.value.allowLate)

const isObjective = (t) => ['SINGLE', 'MULTIPLE', 'JUDGE'].includes(t)
const answeredCount = computed(() => questions.value.filter((q) => hasAnswer(q)).length)

function hasAnswer(q) {
  const v = answers[q.id]
  if (Array.isArray(v)) return v.length > 0
  return v !== null && v !== undefined && String(v).trim() !== ''
}

function multiSelected(qId) {
  const v = answers[qId]
  if (!v) return []
  return String(v).split('')
}

function pickSingle(q, key) { answers[q.id] = key }
function toggleMultiple(q, key) {
  const cur = new Set(multiSelected(q.id))
  if (cur.has(key)) cur.delete(key)
  else cur.add(key)
  answers[q.id] = [...cur].sort().join('')
}

function answerText(qId) {
  const a = submitAnswers.value.find((x) => x.assignmentQuestionId === qId)
  return a ? a.answerText : ''
}
function isChosen(q, key) {
  const txt = answerText(q.id) || ''
  if (q.type === 'MULTIPLE') return txt.includes(key)
  return txt === key
}

// ============ 已批改复盘 ============
const resultAnswers = computed(() => {
  const list = [...submitAnswers.value]
  list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
  return list
})
const rate = computed(() => {
  const total = Number(sub.value.assignmentTotalScore) || 0
  if (!total) return 0
  return Math.round((Number(sub.value.totalScore) || 0) * 1000 / total) / 10
})
function norm(type, raw) {
  if (raw === null || raw === undefined) return ''
  const s = String(raw).trim().toUpperCase()
  if (type === 'MULTIPLE') return [...new Set(s.split('').filter((c) => c >= 'A' && c <= 'Z'))].sort().join('')
  return s
}
function isCorrectOption(ans, key) {
  const std = norm(ans.questionType, ans.correctAnswer)
  return ans.questionType === 'MULTIPLE' ? std.includes(key) : std === key
}
function isWrongOption(ans, key) {
  if (ans.questionType === 'MULTIPLE') return false
  const stu = norm(ans.questionType, ans.answerText)
  return stu === key && !isCorrectOption(ans, key)
}
function hasPendingAppeal(ans) {
  return false // 后端会对重复待处理申诉做校验，这里统一展示入口
}

// ============ 数据加载 ============
async function load() {
  loading.value = true
  try {
    const data = await getStudentAssignment(assignmentId.value)
    asg.value = data.assignment || {}
    questions.value = data.questions || []
    submission.value = data.submission || null
    submitAnswers.value = data.answers || []
    if (data.serverTime) {
      serverOffset.value = new Date(data.serverTime).getTime() - Date.now()
    }
    // 初始化作答区
    Object.keys(answers).forEach((k) => delete answers[k])
    for (const q of questions.value) {
      let val = ''
      if (['SINGLE', 'MULTIPLE', 'JUDGE', 'SHORT', 'CODE'].includes(q.type)) {
        const prev = (data.answers || []).find((a) => a.assignmentQuestionId === q.id)
        val = prev?.answerText || ''
      }
      answers[q.id] = val || (q.type === 'MULTIPLE' ? '' : '')
    }
  } finally {
    loading.value = false
  }
}

function collectAnswers() {
  return questions.value.map((q) => ({ assignmentQuestionId: q.id, answerText: answers[q.id] || '' }))
}

async function saveDraft(showMsg = true) {
  savingDraft.value = true
  try {
    await saveDraftApi(assignmentId.value, { answers: collectAnswers() })
    if (showMsg) ElMessage.success('草稿已保存，可稍后继续作答')
    await load()
  } finally {
    savingDraft.value = false
  }
}

async function submit() {
  if (blocked.value) { ElMessage.error('已超过截止时间且不允许迟交，无法提交'); return }
  const unanswered = questions.value.filter((q) => !hasAnswer(q)).map((q, i) => i + 1)
  const unansweredIdx = questions.value.map((q, i) => (!hasAnswer(q) ? i + 1 : null)).filter(Boolean)
  const lateNote = remainSec.value <= 0 ? `<br/><b style="color:#e11d48">当前已超过截止时间，提交将按迟交处理（扣除 ${asg.value.latePenalty}% 分数）。</b>` : ''
  const unNote = unansweredIdx.length ? `<br/>还有 <b style="color:#d97706">${unansweredIdx.length}</b> 道题未作答（第 ${unansweredIdx.join('、')} 题）。` : ''
  try {
    await ElMessageBox.confirm(
      `<div style="line-height:1.8">确定提交《${asg.value.title}》吗？${unNote}${lateNote}<br/>提交后不可修改。</div>`,
      '提交确认',
      { dangerouslyUseHTMLString: true, type: 'warning', confirmButtonText: '确认提交', cancelButtonText: '再检查一下' }
    )
  } catch (e) { return }
  submitting.value = true
  try {
    await submitAssignment(assignmentId.value, { answers: collectAnswers() })
    ElMessage.success('提交成功！客观题已自动判分，主观题等待老师批改')
    await load()
  } finally {
    submitting.value = false
  }
}

// ============ 申诉 ============
const appealVisible = ref(false)
const appealSaving = ref(false)
const appealTarget = ref(null)
const appealFormRef = ref(null)
const appealForm = reactive({ reason: '' })
const appealRules = {
  reason: [
    { required: true, message: '请填写申诉理由', trigger: 'blur' },
    { min: 5, message: '请至少填写 5 个字的理由，便于老师复核', trigger: 'blur' },
  ],
}
function openAppeal(ans) {
  appealTarget.value = ans
  appealForm.reason = ''
  appealVisible.value = true
}
async function submitAppeal() {
  if (!(await appealFormRef.value.validate().catch(() => false))) return
  appealSaving.value = true
  try {
    await createAppeal({
      submissionId: sub.value.id,
      questionId: appealTarget.value.assignmentQuestionId,
      reason: appealForm.reason,
    })
    ElMessage.success('复核申请已提交，老师处理后会在通知中心告知结果')
    appealVisible.value = false
  } finally {
    appealSaving.value = false
  }
}

onMounted(async () => {
  await load()
  timer = setInterval(() => { nowTick.value = Date.now() }, 1000)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<style scoped>
.countdown {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 8px 14px; border-radius: 12px; font-size: 13px; font-weight: 700;
  background: #ecfdf5; color: #047857; border: 1px solid #a7f3d0;
}
.countdown.warn { background: #fffbeb; color: #b45309; border-color: #fde68a; }
.countdown.danger { background: #fff1f2; color: #be123c; border-color: #fecdd3; }

.answer-bar { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.answer-bar.bottom { position: sticky; bottom: 10px; z-index: 5; box-shadow: 0 10px 30px rgba(30, 41, 90, 0.14); }
.progress-text { font-size: 13px; color: #475569; white-space: nowrap; }
.progress-text b { color: #4338ca; font-size: 16px; }

.judge-row { flex-direction: row !important; flex-wrap: wrap; }
.judge-row .q-option { flex: 1; min-width: 140px; }

.code-input :deep(.el-textarea__inner) {
  font-family: 'JetBrains Mono', 'Cascadia Code', Consolas, 'Courier New', monospace;
  font-size: 13px; line-height: 1.7; background: #fbfcff;
}

.submitted-banner { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; background: linear-gradient(120deg, #ecfdf5, #eef2ff); border: 1px solid #a7f3d0; }
.sb-icon { width: 48px; height: 48px; border-radius: 14px; background: #10b981; color: #fff; display: flex; align-items: center; justify-content: center; font-size: 24px; flex-shrink: 0; }
.submitted-banner h3 { margin: 0 0 6px; color: #065f46; font-size: 16px; }
.submitted-banner p { margin: 0; color: #475569; font-size: 13px; line-height: 1.7; flex: 1; min-width: 240px; }

.subjective-answer { border-radius: 14px; border: 1px solid var(--ch-border); overflow: hidden; }
.sa-label { display: flex; align-items: center; gap: 6px; padding: 8px 14px; background: #f8f9fd; font-size: 12.5px; font-weight: 700; color: #475569; border-bottom: 1px solid var(--ch-border); }
.subjective-answer pre { margin: 0; padding: 14px; font-family: 'JetBrains Mono', 'Cascadia Code', Consolas, 'Microsoft YaHei', monospace; font-size: 13.5px; line-height: 1.8; white-space: pre-wrap; word-break: break-word; color: #1e293b; background: #fff; }
.subjective-answer.dim pre { color: #64748b; }

.result-card { display: flex; gap: 24px; align-items: center; flex-wrap: wrap; background: linear-gradient(125deg, #ffffff 0%, #f5f3ff 55%, #ecfdf5 100%); }
.result-left { min-width: 190px; }
.result-score { font-size: 46px; font-weight: 800; line-height: 1.1; background: linear-gradient(135deg, #4f46e5, #10b981); -webkit-background-clip: text; background-clip: text; color: transparent; }
.result-score span { font-size: 16px; color: var(--ch-text-3); font-weight: 600; margin-left: 6px; -webkit-text-fill-color: #94a3b8; }
.result-mid { display: flex; gap: 10px; flex-wrap: wrap; }
.rm-cell { min-width: 86px; padding: 10px 14px; border-radius: 12px; background: rgba(255, 255, 255, 0.8); border: 1px solid #e6e9f2; display: flex; flex-direction: column; gap: 4px; align-items: center; }
.rm-cell span { font-size: 11.5px; color: var(--ch-text-3); }
.rm-cell b { font-size: 18px; color: var(--ch-ink); }
.result-comment { flex: 1; min-width: 200px; padding: 12px 14px; border-radius: 12px; background: rgba(255, 255, 255, 0.75); border: 1px dashed #c7d2fe; }
.comment-text { font-size: 13.5px; line-height: 1.75; color: #334155; }

.appeal-target { border-radius: 12px; padding: 12px 14px; background: #f5f7ff; border: 1px dashed #c7d2fe; }
</style>