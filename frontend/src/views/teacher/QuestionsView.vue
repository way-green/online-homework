<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>题库管理</h2>
        <p>按课程与知识点维护题目；支持单选、多选、判断、简答、编程五种题型</p>
      </div>
      <div class="actions">
        <el-button @click="kpVisible = true"><el-icon><CollectionTag /></el-icon>&nbsp;知识点管理</el-button>
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>&nbsp;新增题目</el-button>
      </div>
    </div>

    <div class="app-card">
      <div class="toolbar">
        <el-select v-model="query.courseId" placeholder="选择课程" style="width:190px" @change="onCourseChange">
          <el-option v-for="c in courses" :key="c.id" :label="`${c.name}（${c.code}）`" :value="c.id" />
        </el-select>
        <el-select v-model="query.knowledgePointId" placeholder="全部知识点" clearable style="width:170px" @change="search">
          <el-option v-for="k in kps" :key="k.id" :label="k.name" :value="k.id" />
        </el-select>
        <el-select v-model="query.type" placeholder="全部题型" clearable style="width:130px" @change="search">
          <el-option v-for="(v, k) in TYPE_LABEL" :key="k" :label="v" :value="k" />
        </el-select>
        <el-select v-model="query.difficulty" placeholder="全部难度" clearable style="width:120px" @change="search">
          <el-option v-for="(v, k) in DIFF_LABEL" :key="k" :label="v" :value="Number(k)" />
        </el-select>
        <el-input v-model.trim="query.keyword" placeholder="题干关键字" clearable style="width:190px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button @click="search">查询</el-button>
      </div>

      <div class="table-scroll">
        <el-table :data="list" stripe v-loading="loading">
          <el-table-column label="题目" min-width="330">
            <template #default="{ row }">
              <div class="stem-cell" @click="openPreview(row)">{{ row.stem }}</div>
              <div class="small muted mt-8">{{ row.knowledgePointName }} · 创建人 {{ row.creatorName || '—' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="题型" width="96" align="center">
            <template #default="{ row }"><el-tag :type="TYPE_TAG[row.type]" effect="light" size="small">{{ TYPE_LABEL[row.type] }}</el-tag></template>
          </el-table-column>
          <el-table-column label="难度" width="84" align="center">
            <template #default="{ row }"><el-tag :type="DIFF_TAG[row.difficulty]" effect="plain" size="small">{{ DIFF_LABEL[row.difficulty] }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="defaultScore" label="默认分值" width="90" align="center">
            <template #default="{ row }">{{ row.defaultScore }} 分</template>
          </el-table-column>
          <el-table-column label="操作" width="180" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openPreview(row)">预览</el-button>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[8, 12, 20]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="search"
      />
    </div>

    <!-- 预览 -->
    <el-dialog v-model="previewVisible" title="题目预览" width="640px">
      <template v-if="preview">
        <div class="q-head">
          <el-tag :type="TYPE_TAG[preview.type]" effect="light">{{ TYPE_LABEL[preview.type] }}</el-tag>
          <el-tag :type="DIFF_TAG[preview.difficulty]" effect="plain">{{ DIFF_LABEL[preview.difficulty] }} · {{ preview.defaultScore }} 分</el-tag>
          <el-tag effect="plain" type="info">{{ preview.knowledgePointName }}</el-tag>
        </div>
        <div class="q-stem">{{ preview.stem }}</div>
        <div v-if="parseOptions(preview.optionsJson).length" class="q-options">
          <div v-for="o in parseOptions(preview.optionsJson)" :key="o.key" class="q-option" :class="{ correct: isOptionCorrect(preview, o.key) }">
            <span class="opt-key">{{ o.key }}</span><span>{{ o.text }}</span>
          </div>
        </div>
        <div class="answer-box mint"><span class="lbl">参考答案：</span>{{ preview.type === 'JUDGE' ? answerDisplay('JUDGE', preview.answer) : (preview.answer || '见解析') }}</div>
        <div v-if="preview.analysis" class="analysis-box"><b>解析：</b>{{ preview.analysis }}</div>
      </template>
    </el-dialog>

    <!-- 新增/编辑 -->
    <el-dialog v-model="editVisible" :title="form.id ? '编辑题目' : '新增题目'" width="720px" top="4vh" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <div class="grid" style="grid-template-columns: repeat(3, 1fr); gap: 0 12px;">
          <el-form-item label="所属课程" prop="courseId">
            <el-select v-model="form.courseId" style="width:100%" @change="onFormCourseChange">
              <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="知识点" prop="knowledgePointId">
            <el-select v-model="form.knowledgePointId" style="width:100%" placeholder="请选择">
              <el-option v-for="k in formKps" :key="k.id" :label="k.name" :value="k.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="题型" prop="type">
            <el-select v-model="form.type" style="width:100%" @change="onTypeChange">
              <el-option v-for="(v, k) in TYPE_LABEL" :key="k" :label="v" :value="k" />
            </el-select>
          </el-form-item>
          <el-form-item label="难度" prop="difficulty">
            <el-select v-model="form.difficulty" style="width:100%">
              <el-option v-for="(v, k) in DIFF_LABEL" :key="k" :label="v" :value="Number(k)" />
            </el-select>
          </el-form-item>
          <el-form-item label="默认分值" prop="defaultScore">
            <el-input-number v-model="form.defaultScore" :min="1" :max="100" style="width:100%" />
          </el-form-item>
          <el-form-item v-if="form.type === 'CODE'" label="编程语言">
            <el-select v-model="form.language" style="width:100%" clearable placeholder="如 Java / SQL">
              <el-option label="Java" value="Java" />
              <el-option label="C / C++" value="C/C++" />
              <el-option label="Python" value="Python" />
              <el-option label="SQL" value="SQL" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="题干" prop="stem">
          <el-input v-model="form.stem" type="textarea" :rows="3" placeholder="请输入题干，可包含换行与代码片段" />
        </el-form-item>

        <template v-if="['SINGLE', 'MULTIPLE', 'JUDGE'].includes(form.type)">
          <el-form-item v-if="form.type !== 'JUDGE'" label="选项">
            <div style="width:100%">
              <div v-for="(o, idx) in form.options" :key="idx" class="opt-edit-row">
                <el-input v-model="o.key" style="width:64px" disabled />
                <el-input v-model="o.text" placeholder="选项内容" />
                <el-button circle size="small" type="danger" plain :disabled="form.options.length <= 2" @click="removeOption(idx)"><el-icon><Minus /></el-icon></el-button>
              </div>
              <el-button size="small" plain :disabled="form.options.length >= 8" @click="addOption"><el-icon><Plus /></el-icon>&nbsp;添加选项</el-button>
            </div>
          </el-form-item>
          <el-form-item label="正确答案" prop="answer">
            <el-radio-group v-if="form.type === 'SINGLE'" v-model="form.answer">
              <el-radio v-for="o in form.options" :key="o.key" :value="o.key">{{ o.key }}</el-radio>
            </el-radio-group>
            <el-checkbox-group v-else-if="form.type === 'MULTIPLE'" v-model="form.multipleAnswer">
              <el-checkbox v-for="o in form.options" :key="o.key" :value="o.key">{{ o.key }}</el-checkbox>
            </el-checkbox-group>
            <el-radio-group v-else v-model="form.answer">
              <el-radio value="T">正确（T）</el-radio>
              <el-radio value="F">错误（F）</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="参考答案" prop="answer">
            <el-input v-model="form.answer" type="textarea" :rows="4" placeholder="供教师批改时参考的答案要点 / 示例代码" />
          </el-form-item>
        </template>

        <el-form-item label="题目解析">
          <el-input v-model="form.analysis" type="textarea" :rows="3" placeholder="学生提交后可查看的解析与评分要点" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存题目</el-button>
      </template>
    </el-dialog>

    <!-- 知识点管理 -->
    <el-dialog v-model="kpVisible" :title="`知识点管理 · ${currentCourse?.name || ''}`" width="600px">
      <div class="toolbar">
        <el-input v-model.trim="newKp.name" placeholder="新知识点名称" style="width:190px" />
        <el-input v-model.trim="newKp.description" placeholder="说明（可选）" style="flex:1;min-width:150px" />
        <el-button type="primary" @click="addKp"><el-icon><Plus /></el-icon>&nbsp;添加</el-button>
      </div>
      <el-table :data="kps" stripe size="small">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column label="知识点名称" min-width="150">
          <template #default="{ row }">
            <el-input v-if="row._edit" v-model="row._name" size="small" />
            <span v-else>{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column label="说明" min-width="180">
          <template #default="{ row }">
            <el-input v-if="row._edit" v-model="row._desc" size="small" />
            <span v-else class="muted small">{{ row.description || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="center">
          <template #default="{ row }">
            <template v-if="row._edit">
              <el-button link type="primary" @click="saveKp(row)">保存</el-button>
              <el-button link @click="row._edit = false">取消</el-button>
            </template>
            <template v-else>
              <el-button link type="primary" @click="editKp(row)">编辑</el-button>
              <el-button link type="danger" @click="delKp(row)">删除</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getCourses, listKnowledgePoints, createKnowledgePoint, updateKnowledgePoint, deleteKnowledgePoint,
  listQuestions, getQuestion, createQuestion, updateQuestion, deleteQuestion,
} from '../../api'
import { TYPE_LABEL, TYPE_TAG, DIFF_LABEL, DIFF_TAG, parseOptions, answerDisplay } from '../../utils/format'

const courses = ref([])
const kps = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ courseId: null, knowledgePointId: null, type: '', difficulty: null, keyword: '', page: 1, size: 8 })
const currentCourse = computed(() => courses.value.find((c) => c.id === query.courseId))

const LETTERS = 'ABCDEFGH'.split('')

async function loadCourses() {
  courses.value = await getCourses()
  if (!query.courseId && courses.value.length) query.courseId = courses.value[0].id
}

async function loadKps() {
  if (!query.courseId) { kps.value = []; return }
  kps.value = await listKnowledgePoints(query.courseId)
}

async function load() {
  if (!query.courseId) return
  loading.value = true
  try {
    const params = { courseId: query.courseId, page: query.page, size: query.size }
    if (query.knowledgePointId) params.knowledgePointId = query.knowledgePointId
    if (query.type) params.type = query.type
    if (query.difficulty) params.difficulty = query.difficulty
    if (query.keyword) params.keyword = query.keyword
    const data = await listQuestions(params)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() { query.page = 1; load() }

async function onCourseChange() {
  query.knowledgePointId = null
  await loadKps()
  search()
}

// 预览
const previewVisible = ref(false)
const preview = ref(null)
async function openPreview(row) {
  preview.value = await getQuestion(row.id)
  previewVisible.value = true
}
function isOptionCorrect(q, key) {
  if (!q?.answer) return false
  if (q.type === 'MULTIPLE') return q.answer.includes(key)
  return q.answer === key
}

// 编辑
const editVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null, courseId: null, knowledgePointId: null, type: 'SINGLE', difficulty: 1, defaultScore: 5,
  stem: '', options: [], answer: '', multipleAnswer: [], analysis: '', language: '',
})
const formKps = ref([])
const rules = {
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  knowledgePointId: [{ required: true, message: '请选择知识点', trigger: 'change' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  stem: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  answer: [{
    validator: (rule, value, cb) => {
      if (['SINGLE', 'JUDGE', 'SHORT', 'CODE'].includes(form.type)) {
        if (!value) return cb(new Error('请设置正确答案 / 参考答案'))
      }
      cb()
    }, trigger: 'change',
  }],
}
const defaultOptions = () => [{ key: 'A', text: '' }, { key: 'B', text: '' }, { key: 'C', text: '' }, { key: 'D', text: '' }]

async function onFormCourseChange() {
  formKps.value = form.courseId ? await listKnowledgePoints(form.courseId) : []
  form.knowledgePointId = null
}

function onTypeChange() {
  if (['SINGLE', 'MULTIPLE', 'JUDGE'].includes(form.type)) {
    if (!form.options.length) form.options = defaultOptions()
    form.options.forEach((o, i) => { o.key = LETTERS[i] })
    form.answer = form.type === 'JUDGE' ? 'T' : ''
    form.multipleAnswer = []
  } else {
    form.options = []
    form.answer = ''
  }
}

function addOption() {
  if (form.options.length >= 8) return
  form.options.push({ key: LETTERS[form.options.length], text: '' })
}
function removeOption(idx) {
  form.options.splice(idx, 1)
  form.options.forEach((o, i) => { o.key = LETTERS[i] })
  form.multipleAnswer = form.multipleAnswer.filter((k) => k < LETTERS[form.options.length])
  if (form.answer && form.answer >= LETTERS[form.options.length]) form.answer = ''
}

async function openCreate() {
  Object.assign(form, {
    id: null, courseId: query.courseId, knowledgePointId: null, type: 'SINGLE', difficulty: 1, defaultScore: 5,
    stem: '', options: defaultOptions(), answer: '', multipleAnswer: [], analysis: '', language: '',
  })
  formKps.value = form.courseId ? await listKnowledgePoints(form.courseId) : []
  editVisible.value = true
}

async function openEdit(row) {
  const q = await getQuestion(row.id)
  let opts = parseOptions(q.optionsJson)
  if (['SINGLE', 'MULTIPLE'].includes(q.type) && !opts.length) opts = defaultOptions()
  Object.assign(form, {
    id: q.id, courseId: q.courseId, knowledgePointId: q.knowledgePointId, type: q.type, difficulty: q.difficulty,
    defaultScore: q.defaultScore, stem: q.stem, options: opts.map((o) => ({ ...o })),
    answer: q.type === 'MULTIPLE' ? '' : q.answer, multipleAnswer: q.type === 'MULTIPLE' ? q.answer.split('') : [],
    analysis: q.analysis || '', language: q.language || '',
  })
  formKps.value = await listKnowledgePoints(form.courseId)
  editVisible.value = true
}

async function save() {
  if (!(await formRef.value.validate().catch(() => false))) return
  let answer = form.answer
  let optionsJson = null
  if (form.type === 'MULTIPLE') {
    if (!form.multipleAnswer.length) { ElMessage.warning('请至少选择一个正确选项'); return }
    answer = [...form.multipleAnswer].sort().join('')
    if (form.options.some((o) => !o.text.trim())) { ElMessage.warning('请填写完整的选项内容'); return }
    optionsJson = JSON.stringify(form.options.map((o) => ({ key: o.key, text: o.text.trim() })))
  } else if (form.type === 'SINGLE') {
    if (!form.options.some((o) => o.text.trim())) { ElMessage.warning('请填写选项内容'); return }
    optionsJson = JSON.stringify(form.options.map((o) => ({ key: o.key, text: o.text.trim() })))
  }
  saving.value = true
  try {
    const payload = {
      courseId: form.courseId, knowledgePointId: form.knowledgePointId, type: form.type, difficulty: form.difficulty,
      stem: form.stem.trim(), optionsJson, answer, analysis: form.analysis, defaultScore: form.defaultScore,
      language: form.type === 'CODE' ? form.language : null,
    }
    if (form.id) await updateQuestion(form.id, payload)
    else await createQuestion(payload)
    ElMessage.success('题目已保存')
    editVisible.value = false
    if (form.courseId === query.courseId) load()
  } finally {
    saving.value = false
  }
}

function remove(row) {
  ElMessageBox.confirm('确定删除该题目吗？已被作业引用的题目不受影响（作业使用快照）。', '删除确认', { type: 'warning' })
    .then(async () => {
      await deleteQuestion(row.id)
      ElMessage.success('已删除')
      load()
    })
    .catch(() => {})
}

// 知识点管理
const kpVisible = ref(false)
const newKp = reactive({ name: '', description: '' })
async function addKp() {
  if (!newKp.name) { ElMessage.warning('请输入知识点名称'); return }
  await createKnowledgePoint({ courseId: query.courseId, name: newKp.name, description: newKp.description })
  ElMessage.success('已添加')
  newKp.name = ''
  newKp.description = ''
  loadKps()
}
function editKp(row) { row._edit = true; row._name = row.name; row._desc = row.description || '' }
async function saveKp(row) {
  await updateKnowledgePoint(row.id, { courseId: query.courseId, name: row._name, description: row._desc })
  ElMessage.success('已保存')
  loadKps()
}
function delKp(row) {
  ElMessageBox.confirm(`确定删除知识点「${row.name}」吗？`, '删除确认', { type: 'warning' })
    .then(async () => {
      await deleteKnowledgePoint(row.id)
      ElMessage.success('已删除')
      loadKps()
    })
    .catch(() => {})
}

onMounted(async () => {
  await loadCourses()
  await loadKps()
  load()
})
</script>

<style scoped>
.stem-cell {
  color: var(--ch-ink); font-weight: 500; line-height: 1.55; cursor: pointer;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.stem-cell:hover { color: #4f46e5; }
.opt-edit-row { display: flex; gap: 8px; margin-bottom: 8px; align-items: center; }
</style>