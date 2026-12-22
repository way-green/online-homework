<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>作业管理</h2>
        <p>从题库选题组卷、设定截止时间与迟交规则；发布后学生即可在线作答</p>
      </div>
      <div class="actions">
        <el-button v-if="canManage" type="primary" @click="$router.push('/teacher/assignments/new')"><el-icon><Plus /></el-icon>&nbsp;新建作业</el-button>
      </div>
    </div>

    <div class="app-card">
      <div class="toolbar">
        <el-select v-model="query.teachClassId" placeholder="全部教学班" clearable style="width:240px" @change="search">
          <el-option v-for="tc in teachClasses" :key="tc.id" :label="tc.name" :value="tc.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width:130px" @change="search">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="进行中" value="PUBLISHED" />
          <el-option label="已截止" value="CLOSED" />
        </el-select>
        <el-input v-model.trim="query.keyword" placeholder="作业标题关键字" clearable style="width:200px" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button @click="search">查询</el-button>
      </div>

      <div class="table-scroll">
        <el-table :data="list" stripe v-loading="loading">
          <el-table-column label="作业" min-width="260">
            <template #default="{ row }">
              <div class="asg-title" @click="$router.push(`/teacher/assignments/${row.id}`)">{{ row.title }}</div>
              <div class="small muted mt-8">{{ row.courseName }} · {{ row.teachClassName }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="92" align="center">
            <template #default="{ row }"><el-tag :type="asgStatusTag(row.status)" effect="light">{{ asgStatusLabel(row.status) }}</el-tag></template>
          </el-table-column>
          <el-table-column label="题目 / 满分" width="110" align="center">
            <template #default="{ row }">
              <div><b>{{ row.questionCount ?? '—' }}</b> 题</div>
              <div class="small muted">{{ row.totalScore }} 分</div>
            </template>
          </el-table-column>
          <el-table-column label="截止时间" width="150">
            <template #default="{ row }">
              <div>{{ fmtDateTime(row.deadline) }}</div>
              <div class="small" :style="{ color: row.allowLate ? '#d97706' : '#94a3b8' }">{{ row.allowLate ? `可迟交 · 扣 ${row.latePenalty}%` : '不可迟交' }}</div>
            </template>
          </el-table-column>
          <el-table-column v-if="showProgress" label="提交进度" width="190">
            <template #default="{ row }">
              <template v-if="row.status !== 'DRAFT'">
                <div class="small muted" style="margin-bottom:4px;">已提交 {{ row.submittedCount ?? 0 }} / {{ row.studentCount ?? 0 }} · 待批 {{ row.pendingCount ?? 0 }}</div>
                <el-progress :percentage="row.studentCount ? Math.min(100, Math.round((row.submittedCount || 0) * 100 / row.studentCount)) : 0" :stroke-width="7" :show-text="false" color="#4f46e5" />
              </template>
              <span v-else class="small muted">尚未发布</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="$router.push(`/teacher/assignments/${row.id}`)">详情</el-button>
              <el-button v-if="row.status !== 'DRAFT'" link type="primary" @click="$router.push({ path: '/teacher/grading', query: { assignmentId: row.id } })">批改</el-button>
              <template v-if="canManage">
                <el-button v-if="row.status === 'DRAFT'" link type="primary" @click="$router.push(`/teacher/assignments/${row.id}/edit`)">编辑</el-button>
                <el-button v-if="row.status === 'DRAFT'" link type="success" @click="publish(row)">发布</el-button>
                <el-button v-if="row.status === 'PUBLISHED'" link type="warning" @click="close(row)">截止</el-button>
                <el-button v-if="row.status === 'DRAFT'" link type="danger" @click="remove(row)">删除</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <el-empty v-if="!list.length && !loading" description="暂无作业" :image-size="80" />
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
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listAssignments, publishAssignment, closeAssignment, deleteAssignment, getTeachClasses } from '../../api'
import { useUserStore } from '../../store/user'
import { fmtDateTime, asgStatusLabel, asgStatusTag } from '../../utils/format'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const canManage = computed(() => ['TEACHER', 'ADMIN'].includes(store.role))
const showProgress = computed(() => true)

const teachClasses = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({
  teachClassId: route.query.tc ? Number(route.query.tc) : null,
  status: '', keyword: '', page: 1, size: 8,
})

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.teachClassId) params.teachClassId = query.teachClassId
    if (query.status) params.status = query.status
    if (query.keyword) params.keyword = query.keyword
    const data = await listAssignments(params)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}
function search() { query.page = 1; load() }

function publish(row) {
  ElMessageBox.confirm(`发布后学生即可看到并作答「${row.title}」，且不能再修改题目与设置。确定发布吗？`, '发布作业', { type: 'warning', confirmButtonText: '立即发布' })
    .then(async () => {
      await publishAssignment(row.id)
      ElMessage.success('发布成功，已通知学生')
      load()
    })
    .catch(() => {})
}

function close(row) {
  ElMessageBox.confirm(`确定提前截止「${row.title}」吗？截止后未提交的学生将无法再提交。`, '截止作业', { type: 'warning' })
    .then(async () => {
      await closeAssignment(row.id)
      ElMessage.success('已截止')
      load()
    })
    .catch(() => {})
}

function remove(row) {
  ElMessageBox.confirm(`确定删除草稿「${row.title}」吗？`, '删除确认', { type: 'warning' })
    .then(async () => {
      await deleteAssignment(row.id)
      ElMessage.success('已删除')
      load()
    })
    .catch(() => {})
}

onMounted(async () => {
  teachClasses.value = await getTeachClasses()
  load()
})
</script>

<style scoped>
.asg-title { font-weight: 700; color: var(--ch-ink); cursor: pointer; line-height: 1.5; }
.asg-title:hover { color: #4f46e5; }
</style>