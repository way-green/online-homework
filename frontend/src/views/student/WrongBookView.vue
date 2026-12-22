<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>错题本</h2>
        <p>客观题答错或漏选后自动归集，随时回顾错因与解析；答对一次不会自动移除，便于反复复习</p>
      </div>
      <div class="actions">
        <el-button @click="$router.push('/student/analytics')"><el-icon><TrendCharts /></el-icon>&nbsp;查看学情分析</el-button>
      </div>
    </div>

    <div class="grid grid-3">
      <div class="stat-card rose">
        <div class="icon-wrap"><el-icon><Collection /></el-icon></div>
        <div><div class="stat-val">{{ list.length }}</div><div class="stat-label">错题总数</div></div>
      </div>
      <div class="stat-card">
        <div class="icon-wrap"><el-icon><Opportunity /></el-icon></div>
        <div><div class="stat-val">{{ kpCount }}</div><div class="stat-label">涉及知识点</div></div>
      </div>
      <div class="stat-card mint">
        <div class="icon-wrap"><el-icon><Reading /></el-icon></div>
        <div><div class="stat-val">{{ courseCount }}</div><div class="stat-label">涉及课程</div></div>
      </div>
    </div>

    <div class="app-card tight">
      <div class="toolbar" style="margin-bottom:0">
        <el-select v-model="filterCourse" placeholder="全部课程" clearable style="width:190px">
          <el-option v-for="c in courseOptions" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="filterKp" placeholder="全部知识点" clearable style="width:180px">
          <el-option v-for="k in kpOptions" :key="k" :label="k" :value="k" />
        </el-select>
        <el-select v-model="filterType" placeholder="全部题型" clearable style="width:130px">
          <el-option v-for="(v, k) in TYPE_LABEL" :key="k" :label="v" :value="k" />
        </el-select>
        <el-input v-model.trim="keyword" placeholder="搜索题干关键字" clearable style="width:220px">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <span class="small muted" style="margin-left:auto;">共 {{ filtered.length }} 道</span>
      </div>
    </div>

    <el-empty v-if="!filtered.length && !loading" description="没有符合条件的错题，继续保持！" :image-size="90" />

    <div v-for="(w, idx) in filtered" :key="w.answerId" class="question-card">
      <div class="q-head">
        <span class="q-index">{{ idx + 1 }}</span>
        <el-tag :type="TYPE_TAG[w.type]" size="small" effect="light">{{ TYPE_LABEL[w.type] }}</el-tag>
        <el-tag :type="DIFF_TAG[w.difficulty]" size="small" effect="plain">{{ DIFF_LABEL[w.difficulty] }}</el-tag>
        <el-tag size="small" effect="plain" type="info">{{ w.courseName }} · {{ w.knowledgePointName }}</el-tag>
        <span class="small muted" style="margin-left:auto;">{{ w.assignmentTitle }} · {{ fmtDateTime(w.submittedAt) }}</span>
      </div>
      <div class="q-stem">{{ w.stem }}</div>

      <div v-if="parseOptions(w.optionsJson).length" class="q-options">
        <div
          v-for="o in parseOptions(w.optionsJson)" :key="o.key" class="q-option"
          :class="{ correct: isCorrectOpt(w, o.key), wrong: isWrongOpt(w, o.key) }"
        >
          <span class="opt-key">{{ o.key }}</span>
          <span style="flex:1">{{ o.text }}</span>
          <el-tag v-if="isCorrectOpt(w, o.key)" type="success" size="small" effect="light">正确答案</el-tag>
          <el-tag v-if="isWrongOpt(w, o.key)" type="danger" size="small" effect="light">我的选择</el-tag>
        </div>
      </div>

      <div class="answer-box">
        <span class="lbl">我的答案：</span>{{ answerDisplay(w.type, w.myAnswer) }}
        <span style="margin:0 14px;color:#cbd5e1">|</span>
        <span class="lbl">正确答案：</span>{{ answerDisplay(w.type, w.correctAnswer) }}
        <span style="margin-left:12px" class="small" :style="{ color: w.myScore > 0 ? '#d97706' : '#e11d48' }">
          （得分 {{ w.myScore }} / {{ w.maxScore }}{{ w.myScore > 0 ? '，漏选' : '' }}）
        </span>
      </div>
      <div v-if="w.analysis" class="analysis-box"><b>解析：</b>{{ w.analysis }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getWrongBook } from '../../api'
import {
  fmtDateTime, TYPE_LABEL, TYPE_TAG, DIFF_LABEL, DIFF_TAG, parseOptions, answerDisplay,
} from '../../utils/format'

const loading = ref(true)
const list = ref([])
const filterCourse = ref('')
const filterKp = ref('')
const filterType = ref('')
const keyword = ref('')

const courseOptions = computed(() => [...new Set(list.value.map((w) => w.courseName))])
const kpOptions = computed(() => {
  const src = list.value.filter((w) => !filterCourse.value || w.courseName === filterCourse.value)
  return [...new Set(src.map((w) => w.knowledgePointName))]
})
const kpCount = computed(() => new Set(list.value.map((w) => w.knowledgePointName)).size)
const courseCount = computed(() => new Set(list.value.map((w) => w.courseName)).size)

const filtered = computed(() => {
  const k = keyword.value.toLowerCase()
  return list.value.filter((w) => {
    if (filterCourse.value && w.courseName !== filterCourse.value) return false
    if (filterKp.value && w.knowledgePointName !== filterKp.value) return false
    if (filterType.value && w.type !== filterType.value) return false
    if (k && !(w.stem || '').toLowerCase().includes(k)) return false
    return true
  })
})

function norm(type, raw) {
  if (raw === null || raw === undefined) return ''
  const s = String(raw).trim().toUpperCase()
  if (type === 'MULTIPLE') return [...new Set(s.split('').filter((c) => c >= 'A' && c <= 'Z'))].sort().join('')
  return s
}
function isCorrectOpt(w, key) {
  const std = norm(w.type, w.correctAnswer)
  return w.type === 'MULTIPLE' ? std.includes(key) : std === key
}
function isWrongOpt(w, key) {
  if (w.type === 'MULTIPLE') return false
  const stu = norm(w.type, w.myAnswer)
  return stu === key && !isCorrectOpt(w, key)
}

onMounted(async () => {
  try {
    const data = await getWrongBook()
    list.value = data.list || []
  } finally {
    loading.value = false
  }
})
</script>