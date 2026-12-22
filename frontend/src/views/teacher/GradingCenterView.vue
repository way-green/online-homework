<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>批改中心</h2>
        <p>集中查看所有教学班的提交，优先处理「待批改」；主观题支持暂存与复核改分，全程留痕</p>
      </div>
    </div>

    <div class="app-card">
      <div class="toolbar">
        <el-select v-model="query.teachClassId" placeholder="全部教学班" clearable style="width:220px" @change="onTcChange">
          <el-option v-for="tc in teachClasses" :key="tc.id" :label="tc.name" :value="tc.id" />
        </el-select>
        <el-select v-model="query.assignmentId" placeholder="全部作业" clearable style="width:230px" @change="load">
          <el-option v-for="a in assignmentOptions" :key="a.id" :label="a.title" :value="a.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width:130px" @change="load">
          <el-option label="待批改" value="SUBMITTED" />
          <el-option label="已批改" value="GRADED" />
          <el-option label="草稿" value="DRAFT" />
        </el-select>
        <el-input v-model.trim="query.keyword" placeholder="学生姓名 / 学号" clearable style="width:200px" @keyup.enter="load" @clear="load">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>

      <div class="flex gap-8 flex-wrap" style="margin-bottom:12px;">
        <el-tag :type="query.status === 'SUBMITTED' ? 'warning' : 'info'" effect="light" round style="cursor:pointer" @click="quickStatus('SUBMITTED')">待批改 {{ counts.pending }}</el-tag>
        <el-tag :type="query.status === 'GRADED' ? 'success' : 'info'" effect="light" round style="cursor:pointer" @click="quickStatus('GRADED')">已批改 {{ counts.graded }}</el-tag>
        <el-tag :type="query.status === '' ? 'primary' : 'info'" effect="light" round style="cursor:pointer" @click="quickStatus('')">全部 {{ counts.all }}</el-tag>
      </div>

      <div class="table-scroll">
        <el-table :data="list" stripe v-loading="loading">
          <el-table-column label="学生" min-width="140">
            <template #default="{ row }">
              <b>{{ row.studentName }}</b>
              <div class="small muted">{{ row.studentNo }} · {{ row.className }}</div>
            </template>
          </el-table-column>
          <el-table-column label="作业" min-width="220">
            <template #default="{ row }">
              <div class="strong" style="color:var(--ch-ink)">{{ row.assignmentTitle }}</div>
              <div class="small muted">{{ row.courseName }} · {{ row.teachClassName }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="92" align="center">
            <template #default="{ row }"><el-tag :type="SUB_STATUS_TAG[row.status]" effect="light" size="small">{{ SUB_STATUS_LABEL[row.status] }}</el-tag></template>
          </el-table-column>
          <el-table-column label="客观 / 主观 / 总分" width="170" align="center">
            <template #default="{ row }">
              <div v-if="row.status === 'GRADED'">
                <span class="small muted">{{ row.objectiveScore }} + {{ row.subjectiveScore }}</span>
                <b style="color:#4338ca;margin-left:6px;font-size:15px;">{{ row.totalScore }}</b>
                <span class="small muted"> / {{ row.assignmentTotalScore }}</span>
              </div>
              <div v-else-if="row.status === 'SUBMITTED'">
                <span class="small muted">客观题已判 {{ row.objectiveScore }}</span>
              </div>
              <span v-else class="muted">—</span>
            </template>
          </el-table-column>
          <el-table-column label="迟交" width="76" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.isLate" type="danger" size="small" effect="light">迟交</el-tag>
              <span v-else class="muted small">否</span>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="150">
            <template #default="{ row }">{{ fmtDateTime(row.submittedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'DRAFT'" link type="info" @click="$router.push(`/teacher/submissions/${row.id}`)">查看草稿</el-button>
              <el-button v-else link type="primary" @click="$router.push(`/teacher/submissions/${row.id}`)">{{ row.status === 'GRADED' ? '查看 / 复核' : '开始批改' }}</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <el-empty v-if="!list.length && !loading" description="没有符合条件的提交记录" :image-size="80" />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getTeachClasses, listAssignments, listSubmissions } from '../../api'
import { fmtDateTime, SUB_STATUS_LABEL, SUB_STATUS_TAG } from '../../utils/format'

const route = useRoute()
const teachClasses = ref([])
const assignmentOptions = ref([])
const list = ref([])
const loading = ref(false)
const counts = reactive({ all: 0, pending: 0, graded: 0 })
const query = reactive({
  teachClassId: route.query.tc ? Number(route.query.tc) : null,
  assignmentId: route.query.assignmentId ? Number(route.query.assignmentId) : null,
  status: route.query.status !== undefined ? String(route.query.status) : '',
  keyword: '',
})

async function loadAssignmentOptions() {
  const data = await listAssignments({ teachClassId: query.teachClassId || undefined, page: 1, size: 100 })
  assignmentOptions.value = (data.records || []).filter((a) => a.status !== 'DRAFT')
  if (query.assignmentId && !assignmentOptions.value.some((a) => a.id === query.assignmentId)) {
    query.assignmentId = null
  }
}

async function onTcChange() {
  query.assignmentId = null
  await loadAssignmentOptions()
  load()
}

function quickStatus(s) {
  query.status = s
  load()
}

async function loadCounts() {
  try {
    const params = { teachClassId: query.teachClassId || undefined, assignmentId: query.assignmentId || undefined }
    const all = await listSubmissions(params)
    counts.all = all.length
    counts.pending = all.filter((s) => s.status === 'SUBMITTED').length
    counts.graded = all.filter((s) => s.status === 'GRADED').length
  } catch (e) { /* ignore */ }
}

async function load() {
  loading.value = true
  try {
    const params = {}
    if (query.teachClassId) params.teachClassId = query.teachClassId
    if (query.assignmentId) params.assignmentId = query.assignmentId
    if (query.status) params.status = query.status
    if (query.keyword) params.keyword = query.keyword
    list.value = await listSubmissions(params)
    loadCounts()
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  teachClasses.value = await getTeachClasses()
  await loadAssignmentOptions()
  load()
})
</script>