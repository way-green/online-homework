<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>申诉处理</h2>
        <p>学生可对已批改的主观题提出成绩复核申请；同意改分后系统自动重算总分、写入日志并通知学生</p>
      </div>
      <div class="actions">
        <el-button @click="load" :loading="loading"><el-icon><Refresh /></el-icon>&nbsp;刷新</el-button>
      </div>
    </div>

    <div class="app-card">
      <el-tabs v-model="tab" @tab-change="load">
        <el-tab-pane label="待处理" name="PENDING" />
        <el-tab-pane label="已采纳" name="ACCEPTED" />
        <el-tab-pane label="已驳回" name="REJECTED" />
        <el-tab-pane label="全部" name="" />
      </el-tabs>

      <div v-loading="loading">
        <el-empty v-if="!list.length && !loading" :description="tab === 'PENDING' ? '太棒了，没有待处理的申诉' : '暂无申诉记录'" :image-size="90" />
        <div v-for="ap in list" :key="ap.id" class="appeal-card">
          <div class="ap-head">
            <div class="flex items-center gap-8 flex-wrap">
              <el-tag :type="APPEAL_STATUS_TAG[ap.status]" effect="light">{{ APPEAL_STATUS_LABEL[ap.status] }}</el-tag>
              <b style="color:var(--ch-ink)">{{ ap.studentName }}</b>
              <span class="small muted">{{ ap.studentNo }} · {{ ap.teachClassName }}</span>
            </div>
            <span class="small muted">{{ fmtDateTime(ap.createdAt, true) }}</span>
          </div>
          <div class="ap-body">
            <div class="ap-line"><span class="lbl">作业</span>{{ ap.assignmentTitle }}（{{ ap.courseName }}）</div>
            <div class="ap-line"><span class="lbl">题目</span><el-tag size="small" :type="TYPE_TAG[ap.questionType]" effect="light">{{ TYPE_LABEL[ap.questionType] }}</el-tag></div>
            <div class="ap-stem">{{ ap.questionStem }}</div>
            <div class="ap-scores">
              <span>原评分：<b>{{ ap.oldScore }}</b> / {{ ap.maxScore }} 分</span>
              <span v-if="ap.adjustScore !== null && ap.adjustScore !== undefined" style="color:#059669">调整后：<b>{{ ap.adjustScore }}</b> 分</span>
            </div>
            <div class="ap-reason"><span class="lbl">学生申诉理由</span>{{ ap.reason }}</div>
            <div v-if="ap.reply" class="ap-reply">
              <div class="flex items-center gap-8 small muted" style="margin-bottom:4px;">
                <el-icon><ChatLineRound /></el-icon>处理意见 · {{ ap.handlerName || '教师' }} · {{ fmtDateTime(ap.handledAt, true) }}
              </div>
              <div>{{ ap.reply }}</div>
            </div>
          </div>
          <div v-if="ap.status === 'PENDING'" class="ap-foot">
            <el-button type="primary" @click="openHandle(ap)"><el-icon><EditPen /></el-icon>&nbsp;处理申诉</el-button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" title="处理成绩复核申请" width="540px" :close-on-click-modal="false">
      <div v-if="current" class="handle-info">
        <div><b>{{ current.studentName }}</b> 对《{{ current.assignmentTitle }}》中一道{{ TYPE_LABEL[current.questionType] }}提出复核，原评分 <b style="color:#4338ca">{{ current.oldScore }}</b> / {{ current.maxScore }} 分。</div>
        <div class="small muted mt-8">申诉理由：{{ current.reason }}</div>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px" class="mt-16">
        <el-form-item label="处理结果" prop="accept">
          <el-radio-group v-model="form.accept">
            <el-radio :value="false">驳回申诉（维持原分）</el-radio>
            <el-radio :value="true">同意申诉并调整分数</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.accept" label="调整后分数" prop="adjustScore">
          <el-input-number v-model="form.adjustScore" :min="0" :max="current?.maxScore || 100" :step="0.5" :precision="1" style="width:180px" />
          <span class="small muted" style="margin-left:8px;">/ {{ current?.maxScore }} 分（原 {{ current?.oldScore }} 分）</span>
        </el-form-item>
        <el-form-item label="处理意见" prop="reply">
          <el-input v-model="form.reply" type="textarea" :rows="3" placeholder="请填写处理意见，将通知给学生" maxlength="300" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listAppeals, handleAppeal } from '../../api'
import { fmtDateTime, TYPE_LABEL, TYPE_TAG, APPEAL_STATUS_LABEL, APPEAL_STATUS_TAG } from '../../utils/format'

const tab = ref('PENDING')
const list = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    list.value = await listAppeals(tab.value)
  } finally {
    loading.value = false
  }
}

const visible = ref(false)
const saving = ref(false)
const current = ref(null)
const formRef = ref(null)
const form = reactive({ accept: false, adjustScore: null, reply: '' })
const rules = {
  accept: [{ required: true, message: '请选择处理结果', trigger: 'change' }],
  adjustScore: [{
    validator: (rule, value, cb) => {
      if (form.accept && (value === null || value === undefined)) return cb(new Error('请填写调整后的分数'))
      cb()
    }, trigger: 'change',
  }],
  reply: [{ required: true, message: '请填写处理意见', trigger: 'blur' }],
}

function openHandle(ap) {
  current.value = ap
  form.accept = false
  form.adjustScore = Number(ap.oldScore)
  form.reply = ''
  visible.value = true
}

async function submit() {
  if (!(await formRef.value.validate().catch(() => false))) return
  if (form.accept && form.adjustScore === Number(current.value.oldScore)) {
    ElMessage.warning('调整后分数与原分数相同，无需改分；如维持原分请选择「驳回申诉」')
    return
  }
  saving.value = true
  try {
    await handleAppeal(current.value.id, {
      accept: form.accept, reply: form.reply,
      adjustScore: form.accept ? form.adjustScore : null,
    })
    ElMessage.success(form.accept ? '已采纳申诉并更新成绩' : '已驳回申诉')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.appeal-card { border: 1px solid var(--ch-border); border-radius: 16px; padding: 16px 18px; margin-bottom: 14px; background: #fcfdff; transition: all 0.18s; }
.appeal-card:hover { border-color: #c7d2fe; box-shadow: 0 8px 22px rgba(79, 70, 229, 0.07); }
.ap-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; padding-bottom: 10px; border-bottom: 1px dashed var(--ch-border); }
.ap-body { padding-top: 12px; display: flex; flex-direction: column; gap: 8px; }
.ap-line { font-size: 13.5px; color: #334155; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.ap-line .lbl, .ap-reason .lbl { font-weight: 700; color: #4338ca; }
.ap-stem { font-size: 13.5px; color: var(--ch-ink); background: #f8f9fd; border-radius: 10px; padding: 10px 12px; line-height: 1.7; white-space: pre-wrap; }
.ap-scores { display: flex; gap: 20px; font-size: 13px; color: #475569; }
.ap-reason { font-size: 13.5px; color: #334155; line-height: 1.7; }
.ap-reason .lbl { margin-right: 8px; }
.ap-reply { border-radius: 12px; background: #f0fdf9; border: 1px solid #a7f3d0; padding: 10px 12px; font-size: 13px; color: #065f46; line-height: 1.7; }
.ap-foot { display: flex; justify-content: flex-end; margin-top: 12px; padding-top: 12px; border-top: 1px dashed var(--ch-border); }
.handle-info { border-radius: 12px; background: #f5f7ff; border: 1px dashed #c7d2fe; padding: 12px 14px; font-size: 13.5px; line-height: 1.7; }
</style>