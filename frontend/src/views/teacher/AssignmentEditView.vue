<template>
  <div class="page" v-loading="loadingPage">
    <div class="page-head">
      <div>
        <h2>{{ isEdit ? '编辑作业' : '新建作业' }}</h2>
        <p>选择教学班并从该课程题库中挑题组卷，设置分值与作答规则；保存草稿后可随时发布</p>
      </div>
      <div class="actions">
        <el-button @click="$router.back()"><el-icon><ArrowLeft /></el-icon>&nbsp;返回</el-button>
      </div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="96px" label-position="top">
      <div class="grid" style="grid-template-columns: 1fr 1.05fr; align-items: start;">
        <!-- 左：基础设置 -->
        <div class="app-card">
          <div class="card-title"><h3>基础设置</h3></div>
          <el-form-item label="教学班" prop="teachClassId">
            <el-select v-model="form.teachClassId" placeholder="请选择教学班（题库将自动对应该课程）" style="width:100%" @change="onTcChange">
              <el-option v-for="tc in teachClasses" :key="tc.id" :label="`${tc.name} · ${tc.semester}`" :value="tc.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="作业标题" prop="title">
            <el-input v-model.trim="form.title" placeholder="如：第三章 查找与排序综合测验" maxlength="80" show-word-limit />
          </el-form-item>
          <el-form-item label="作业说明">
            <el-input v-model="form.description" type="textarea" :rows="3" placeholder="向学生说明作答要求、范围或注意事项" />
          </el-form-item>
          <div class="grid" style="grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 14px;">
            <el-form-item label="开始时间" prop="startTime">
              <el-date-picker v-model="form.startTime" type="datetime" placeholder="选择开始时间" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" />
            </el-form-item>
            <el-form-item label="截止时间" prop="deadline">
              <el-date-picker v-model="form.deadline" type="datetime" placeholder="选择截止时间" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" />
            </el-form-item>
          </div>
          <div class="grid" style="grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 14px;">
            <el-form-item label="允许迟交">
              <div class="flex items-center gap-12">
                <el-switch v-model="form.allowLateBool" active-text="允许" inactive-text="禁止" inline-prompt />
                <span class="small muted">{{ form.allowLateBool ? '截止后仍可提交，按比例扣分' : '截止后无法提交' }}</span>
              </div>
            </el-form-item>
            <el-form-item v-if="form.allowLateBool" label="迟交扣分比例" prop="latePenalty">
              <el-input-number v-model="form.latePenalty" :min="0" :max="100" :step="5" style="width:100%" />
              <span class="small muted">%</span>
            </el-form-item>
          </div>
          <el-form-item label="题目乱序">
            <el-switch v-model="form.shuffleBool" active-text="乱序" inactive-text="顺序" inline-prompt />
            <span class="small muted" style="margin-left:10px;">开启后每个学生看到的题目顺序随机（当前版本按题库顺序展示）</span>
          </el-form-item>

          <div class="tip-card">
            <div class="tip-title"><el-icon><InfoFilled /></el-icon>组卷说明</div>
            <ul>
              <li>只能选择与教学班课程一致的题目，作业保存时会生成题目快照，之后修改题库不影响已布置作业。</li>
              <li>客观题（单选 / 多选 / 判断）提交后自动判分；多选漏选按比例给分，错选不得分。</li>
              <li>主观题（简答 / 编程）由教师或助教在批改中心人工打分。</li>
            </ul>
          </div>
        </div>

        <!-- 右：题目列表 -->
        <div class="app-card">
          <div class="card-title">
            <h3>作业题目（{{ selected.length }} 题 · 共 {{ totalScore }} 分）</h3>
            <el-button type="primary" plain :disabled="!form.teachClassId" @click="openPicker"><el-icon><Plus /></el-icon>&nbsp;从题库选题</el-button>
          </div>

          <el-empty v-if="!selected.length" :description="form.teachClassId ? '还没有选择题目，点击右上角「从题库选题」' : '请先在左侧选择教学班'" :image-size="90" />

          <div v-for="(item, idx) in selected" :key="item.questionId" class="picked-item">
            <div class="picked-head">
              <span class="q-index">Q{{ idx + 1 }}</span>
              <el-tag :type="TYPE_TAG[item.q.type]" size="small" effect="light">{{ TYPE_LABEL[item.q.type] }}</el-tag>
              <el-tag size="small" effect="plain" type="info">{{ item.q.knowledgePointName || '未分类' }}</el-tag>
              <span class="small muted" style="margin-left:auto;">{{ DIFF_LABEL[item.q.difficulty] }}</span>
            </div>
            <div class="picked-stem">{{ item.q.stem }}</div>
            <div class="picked-foot">
              <span class="small muted">本题分值</span>
              <el-input-number v-model="item.score" :min="1" :max="200" :step="1" size="small" style="width:110px" />
              <span class="small muted">分</span>
              <div style="margin-left:auto" class="flex gap-8">
                <el-button circle size="small" :disabled="idx === 0" @click="move(idx, -1)"><el-icon><Top /></el-icon></el-button>
                <el-button circle size="small" :disabled="idx === selected.length - 1" @click="move(idx, 1)"><el-icon><Bottom /></el-icon></el-button>
                <el-button circle size="small" type="danger" plain @click="selected.splice(idx, 1)"><el-icon><Delete /></el-icon></el-button>
              </div>
            </div>
          </div>

          <div class="submit-bar">
            <div>
              <div class="small muted">题目数 / 总分</div>
              <div class="strong" style="font-size:16px;color:#4338ca;">{{ selected.length }} 题 / {{ totalScore }} 分</div>
            </div>
            <div class="flex gap-8">
              <el-button :loading="saving" @click="save(false)">保存草稿</el-button>
              <el-button type="primary" :loading="saving" @click="save(true)"><el-icon><Promotion /></el-icon>&nbsp;保存并发布</el-button>
            </div>
          </div>
        </div>
      </div>
    </el-form>

    <!-- 选题对话框 -->
    <el-dialog v-model="pickerVisible" :title="`从题库选题 · ${pickerCourse?.name || ''}`" width="860px" top="4vh">
      <div class="toolbar">
        <el-select v-model="pickerQuery.knowledgePointId" placeholder="全部知识点" clearable style="width:160px" @change="searchQuestions">
          <el-option v-for="k in pickerKps" :key="k.id" :label="k.name" :value="k.id" />
        </el-select>
        <el-select v-model="pickerQuery.type" placeholder="全部题型" clearable style="width:120px" @change="searchQuestions">
          <el-option v-for="(v, k) in TYPE_LABEL" :key="k" :label="v" :value="k" />
        </el-select>
        <el-input v-model.trim="pickerQuery.keyword" placeholder="题干关键字" clearable style="width:200px" @keyup.enter="searchQuestions" @clear="searchQuestions">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button @click="searchQuestions">查询</el-button>
      </div>

      <div class="table-scroll" style="max-height: 52vh; overflow-y: auto;" v-loading="pickerLoading">
        <el-table :data="pickerList" size="small" stripe>
          <el-table-column label="题目" min-width="330">
            <template #default="{ row }">
              <div class="picker-stem">{{ row.stem }}</div>
              <div class="small muted mt-8">{{ row.knowledgePointName }} · {{ DIFF_LABEL[row.difficulty] }} · 默认 {{ row.defaultScore }} 分</div>
            </template>
          </el-table-column>
          <el-table-column label="题型" width="86" align="center">
            <template #default="{ row }"><el-tag :type="TYPE_TAG[row.type]" size="small" effect="light">{{ TYPE_LABEL[row.type] }}</el-tag></template>
          </el-table-column>
          <el-table-column label="操作" width="96" align="center">
            <template #default="{ row }">
              <el-button v-if="!isPicked(row.id)" size="small" type="primary" plain @click="addQuestion(row)">加入</el-button>
              <el-tag v-else type="success" size="small" effect="light">已加入</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!pickerList.length && !pickerLoading" description="没有符合条件的题目" :image-size="70" />
      </div>
      <el-pagination
        v-model:current-page="pickerQuery.page"
        :page-size="pickerQuery.size"
        :total="pickerTotal"
        layout="total, prev, pager, next"
        @current-change="loadPicker"
      />
      <template #footer>
        <span class="small muted" style="float:left;line-height:32px;">已选 {{ selected.length }} 题</span>
        <el-button type="primary" @click="pickerVisible = false">完成选题</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getTeachClasses, getCourses, listKnowledgePoints, listQuestions, getAssignment,
  createAssignment, updateAssignment, publishAssignment,
} from '../../api'
import { TYPE_LABEL, TYPE_TAG, DIFF_LABEL } from '../../utils/format'

const route = useRoute()
const router = useRouter()
const isEdit = computed(() => !!route.params.id)

const loadingPage = ref(false)
const saving = ref(false)
const formRef = ref(null)
const teachClasses = ref([])
const courses = ref([])
const selected = ref([])

const pad = (n) => String(n).padStart(2, '0')
function defaultDate(offsetDays, hour = 8, minute = 0) {
  const d = new Date(Date.now() + offsetDays * 86400000)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(hour)}:${pad(minute)}:00`
}

const form = reactive({
  teachClassId: null, title: '', description: '',
  startTime: defaultDate(0, 8, 0), deadline: defaultDate(7, 23, 59),
  allowLateBool: true, latePenalty: 10, shuffleBool: false,
})

const tcCourse = computed(() => {
  const tc = teachClasses.value.find((t) => t.id === form.teachClassId)
  if (!tc) return null
  return { id: tc.courseId, name: tc.courseName }
})

const totalScore = computed(() => selected.value.reduce((s, it) => s + (Number(it.score) || 0), 0))

const rules = {
  teachClassId: [{ required: true, message: '请选择教学班', trigger: 'change' }],
  title: [{ required: true, message: '请输入作业标题', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  deadline: [
    { required: true, message: '请选择截止时间', trigger: 'change' },
    {
      validator: (rule, value, cb) => {
        if (value && form.startTime && new Date(value).getTime() <= new Date(form.startTime).getTime()) cb(new Error('截止时间必须晚于开始时间'))
        else cb()
      },
      trigger: 'change',
    },
  ],
}

async function onTcChange() {
  selected.value = []
}

// ============ 选题器 ============
const pickerVisible = ref(false)
const pickerKps = ref([])
const pickerList = ref([])
const pickerTotal = ref(0)
const pickerLoading = ref(false)
const pickerQuery = reactive({ knowledgePointId: null, type: '', keyword: '', page: 1, size: 6 })
const pickerCourse = computed(() => tcCourse.value)

function isPicked(id) { return selected.value.some((s) => s.questionId === id) }

async function openPicker() {
  if (!pickerCourse.value) { ElMessage.warning('请先选择教学班'); return }
  pickerVisible.value = true
  pickerQuery.page = 1
  pickerQuery.knowledgePointId = null
  pickerQuery.type = ''
  pickerQuery.keyword = ''
  pickerKps.value = await listKnowledgePoints(pickerCourse.value.id)
  loadPicker()
}

async function loadPicker() {
  if (!pickerCourse.value) return
  pickerLoading.value = true
  try {
    const params = { courseId: pickerCourse.value.id, page: pickerQuery.page, size: pickerQuery.size }
    if (pickerQuery.knowledgePointId) params.knowledgePointId = pickerQuery.knowledgePointId
    if (pickerQuery.type) params.type = pickerQuery.type
    if (pickerQuery.keyword) params.keyword = pickerQuery.keyword
    const data = await listQuestions(params)
    pickerList.value = data.records || []
    pickerTotal.value = data.total || 0
  } finally {
    pickerLoading.value = false
  }
}
function searchQuestions() { pickerQuery.page = 1; loadPicker() }

function addQuestion(q) {
  if (isPicked(q.id)) return
  selected.value.push({ questionId: q.id, score: Number(q.defaultScore) || 5, q })
  ElMessage.success('已加入作业')
}

function move(idx, dir) {
  const target = idx + dir
  if (target < 0 || target >= selected.value.length) return
  const arr = selected.value
  ;[arr[idx], arr[target]] = [arr[target], arr[idx]]
}

// ============ 保存 ============
async function save(publishAfter) {
  if (!(await formRef.value.validate().catch(() => false))) return
  if (!selected.value.length) { ElMessage.warning('请至少选择一道题目'); return }
  if (selected.value.some((it) => !it.score || it.score <= 0)) { ElMessage.warning('题目分值必须大于 0'); return }
  if (publishAfter && new Date(form.deadline).getTime() <= Date.now()) { ElMessage.warning('截止时间已过，请先调整截止时间再发布'); return }
  const payload = {
    teachClassId: form.teachClassId, title: form.title, description: form.description,
    startTime: form.startTime, deadline: form.deadline,
    allowLate: form.allowLateBool ? 1 : 0,
    latePenalty: form.allowLateBool ? form.latePenalty : 0,
    shuffleQuestions: form.shuffleBool ? 1 : 0,
    questions: selected.value.map((it) => ({ questionId: it.questionId, score: it.score })),
  }
  saving.value = true
  try {
    let id = route.params.id
    if (id) await updateAssignment(id, payload)
    else {
      const created = await createAssignment(payload)
      id = created.id
    }
    if (publishAfter) {
      await publishAssignment(id)
      ElMessage.success('发布成功，已通知教学班学生')
    } else {
      ElMessage.success('草稿已保存')
    }
    router.replace(`/teacher/assignments/${id}`)
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  loadingPage.value = true
  try {
    const [tcs, cs] = await Promise.all([getTeachClasses(), getCourses()])
    teachClasses.value = tcs
    courses.value = cs
    if (isEdit.value) {
      const detail = await getAssignment(route.params.id)
      const a = detail.assignment
      if (a.status !== 'DRAFT') {
        ElMessage.warning('已发布的作业不能再修改题目与设置')
        router.replace(`/teacher/assignments/${a.id}`)
        return
      }
      Object.assign(form, {
        teachClassId: a.teachClassId, title: a.title, description: a.description || '',
        startTime: a.startTime, deadline: a.deadline,
        allowLateBool: a.allowLate === 1, latePenalty: a.latePenalty || 0, shuffleBool: a.shuffleQuestions === 1,
      })
      selected.value = (detail.questions || []).map((q) => ({
        questionId: q.questionId, score: Number(q.score),
        q: { id: q.questionId, type: q.type, stem: q.stem, difficulty: q.difficulty, knowledgePointName: q.knowledgePointName, defaultScore: q.score },
      }))
    }
  } finally {
    loadingPage.value = false
  }
})
</script>

<style scoped>
.tip-card { margin-top: 6px; border-radius: 14px; padding: 12px 14px; background: #f5f7ff; border: 1px dashed #c7d2fe; }
.tip-title { display: flex; align-items: center; gap: 6px; font-weight: 700; color: #4338ca; font-size: 13px; margin-bottom: 6px; }
.tip-card ul { margin: 0; padding-left: 18px; color: #64748b; font-size: 12.5px; line-height: 1.9; }

.picked-item { border: 1px solid var(--ch-border); border-radius: 14px; padding: 14px; margin-bottom: 12px; background: #fcfdff; transition: all 0.18s; }
.picked-item:hover { border-color: #c7d2fe; box-shadow: 0 6px 18px rgba(79, 70, 229, 0.06); }
.picked-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 8px; }
.picked-stem { font-size: 14px; line-height: 1.7; color: var(--ch-ink); white-space: pre-wrap; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.picked-foot { display: flex; align-items: center; gap: 8px; margin-top: 12px; padding-top: 10px; border-top: 1px dashed var(--ch-border); }

.picker-stem { font-size: 13px; line-height: 1.6; color: var(--ch-ink); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.submit-bar {
  display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap;
  margin-top: 8px; padding: 14px 16px; border-radius: 14px;
  background: linear-gradient(120deg, #eef2ff, #ecfdf5); border: 1px solid #e0e7ff;
}

@media (max-width: 1000px) {
  .grid { grid-template-columns: 1fr !important; }
}
</style>