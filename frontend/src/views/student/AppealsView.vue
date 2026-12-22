<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>成绩复核</h2>
        <p>对已批改作业中的主观题评分有疑问时，可在作业结果页提交复核申请，并在此查看老师的处理结果</p>
      </div>
      <div class="actions">
        <el-button @click="$router.push('/student/assignments')"><el-icon><Notebook /></el-icon>&nbsp;去作业列表发起复核</el-button>
      </div>
    </div>

    <div class="app-card">
      <div class="flex gap-8 flex-wrap" style="margin-bottom:12px;">
        <el-tag :type="tab === '' ? 'primary' : 'info'" effect="light" round style="cursor:pointer" @click="tab = ''">全部 {{ list.length }}</el-tag>
        <el-tag :type="tab === 'PENDING' ? 'warning' : 'info'" effect="light" round style="cursor:pointer" @click="tab = 'PENDING'">待处理 {{ count('PENDING') }}</el-tag>
        <el-tag :type="tab === 'ACCEPTED' ? 'success' : 'info'" effect="light" round style="cursor:pointer" @click="tab = 'ACCEPTED'">已采纳 {{ count('ACCEPTED') }}</el-tag>
        <el-tag :type="tab === 'REJECTED' ? 'danger' : 'info'" effect="light" round style="cursor:pointer" @click="tab = 'REJECTED'">已驳回 {{ count('REJECTED') }}</el-tag>
      </div>

      <el-empty v-if="!filtered.length && !loading" description="暂无成绩复核记录。如对主观题评分有疑问，可前往对应作业的结果页提交申请。" :image-size="90" />
      <div v-for="ap in filtered" :key="ap.id" class="appeal-card">
        <div class="ap-head">
          <div class="flex items-center gap-8 flex-wrap">
            <el-tag :type="APPEAL_STATUS_TAG[ap.status]" effect="light">{{ APPEAL_STATUS_LABEL[ap.status] }}</el-tag>
            <b style="color:var(--ch-ink)">{{ ap.assignmentTitle }}</b>
            <span class="small muted">{{ ap.courseName }} · {{ ap.teachClassName }}</span>
          </div>
          <span class="small muted">申请于 {{ fmtDateTime(ap.createdAt, true) }}</span>
        </div>
        <div class="ap-body">
          <div class="ap-line">
            <el-tag size="small" :type="TYPE_TAG[ap.questionType]" effect="light">{{ TYPE_LABEL[ap.questionType] }}</el-tag>
            <span>原评分：<b>{{ ap.oldScore }}</b> / {{ ap.maxScore }} 分</span>
            <span v-if="ap.adjustScore !== null && ap.adjustScore !== undefined" style="color:#059669;font-weight:700;">调整后：{{ ap.adjustScore }} 分</span>
          </div>
          <div class="ap-stem">{{ ap.questionStem }}</div>
          <div class="ap-reason"><span class="lbl">我的申诉理由</span>{{ ap.reason }}</div>
          <div v-if="ap.reply" class="ap-reply" :class="ap.status">
            <div class="flex items-center gap-8 small" style="margin-bottom:4px;opacity:.8;">
              <el-icon><ChatLineRound /></el-icon>老师处理意见 · {{ ap.handlerName || '教师' }} · {{ fmtDateTime(ap.handledAt, true) }}
            </div>
            <div>{{ ap.reply }}</div>
          </div>
          <div v-else class="pending-tip"><el-icon><Clock /></el-icon> 老师还未处理，请耐心等待，处理结果会通过通知中心告知你。</div>
        </div>
        <div class="ap-foot">
          <el-button round size="small" @click="$router.push(`/student/assignments/${ap.submissionId ? assignmentOf(ap) : ''}`)">查看作业结果</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { myAppeals, getStudentAssignments } from '../../api'
import { fmtDateTime, TYPE_LABEL, TYPE_TAG, APPEAL_STATUS_LABEL, APPEAL_STATUS_TAG } from '../../utils/format'

const router = useRouter()
const loading = ref(true)
const list = ref([])
const tab = ref('')
const assignments = ref([])

const filtered = computed(() => list.value.filter((a) => !tab.value || a.status === tab.value))
function count(s) { return list.value.filter((a) => a.status === s).length }
function assignmentOf(ap) {
  // Appeal 列表未直接携带 assignmentId，通过标题匹配学生作业列表
  const hit = assignments.value.find((a) => a.title === ap.assignmentTitle && a.courseName === ap.courseName)
  return hit ? hit.id : ''
}

onMounted(async () => {
  try {
    const [apps, asgs] = await Promise.all([myAppeals(), getStudentAssignments()])
    list.value = apps || []
    assignments.value = asgs || []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.appeal-card { border: 1px solid var(--ch-border); border-radius: 16px; padding: 16px 18px; margin-bottom: 14px; background: #fcfdff; transition: all 0.18s; }
.appeal-card:hover { border-color: #c7d2fe; box-shadow: 0 8px 22px rgba(79, 70, 229, 0.07); }
.ap-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; padding-bottom: 10px; border-bottom: 1px dashed var(--ch-border); }
.ap-body { padding-top: 12px; display: flex; flex-direction: column; gap: 8px; }
.ap-line { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; font-size: 13px; color: #475569; }
.ap-stem { font-size: 13.5px; color: var(--ch-ink); background: #f8f9fd; border-radius: 10px; padding: 10px 12px; line-height: 1.7; white-space: pre-wrap; }
.ap-reason { font-size: 13.5px; color: #334155; line-height: 1.7; }
.ap-reason .lbl { font-weight: 700; color: #4338ca; margin-right: 8px; }
.ap-reply { border-radius: 12px; padding: 10px 12px; font-size: 13px; line-height: 1.7; }
.ap-reply.ACCEPTED { background: #ecfdf5; border: 1px solid #a7f3d0; color: #065f46; }
.ap-reply.REJECTED { background: #fff1f2; border: 1px solid #fecdd3; color: #9f1239; }
.pending-tip { display: flex; align-items: center; gap: 6px; font-size: 12.5px; color: #b45309; background: #fffbeb; border: 1px dashed #fde68a; border-radius: 10px; padding: 8px 12px; }
.ap-foot { display: flex; justify-content: flex-end; margin-top: 12px; padding-top: 12px; border-top: 1px dashed var(--ch-border); }
</style>