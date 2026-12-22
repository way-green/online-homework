<template>
  <div class="page" v-loading="loading">
    <div class="hero-banner">
      <div class="hero-chip"><el-icon><Monitor /></el-icon> 教师工作台 · {{ store.roleLabel }}</div>
      <h2>{{ greeting() }}，{{ store.user?.realName }}老师</h2>
      <p v-if="store.role === 'ASSISTANT'">你当前以助教身份协助 {{ data.teachClassCount ?? 0 }} 个教学班，共有 {{ data.pendingGradeCount ?? 0 }} 份提交等待批改、{{ data.pendingAppealCount ?? 0 }} 条成绩复核申请待处理。</p>
      <p v-else>你本学期共负责 {{ data.teachClassCount ?? 0 }} 个教学班、{{ data.studentCount ?? 0 }} 名学生，已发布 {{ data.assignmentCount ?? 0 }} 次作业，目前有 {{ data.pendingGradeCount ?? 0 }} 份提交待批改、{{ data.pendingAppealCount ?? 0 }} 条申诉待处理。</p>
      <div class="hero-actions">
        <el-button round type="success" @click="$router.push('/teacher/grading')"><el-icon><EditPen /></el-icon>&nbsp;去批改</el-button>
        <el-button round @click="$router.push('/teacher/assignments')"><el-icon><Document /></el-icon>&nbsp;作业管理</el-button>
        <el-button round @click="$router.push('/teacher/analytics')"><el-icon><TrendCharts /></el-icon>&nbsp;学情分析</el-button>
      </div>
    </div>

    <div class="grid grid-4">
      <div class="stat-card">
        <div class="icon-wrap"><el-icon><Management /></el-icon></div>
        <div><div class="stat-val">{{ data.teachClassCount ?? 0 }}</div><div class="stat-label">授课教学班</div></div>
      </div>
      <div class="stat-card mint">
        <div class="icon-wrap"><el-icon><UserFilled /></el-icon></div>
        <div><div class="stat-val">{{ data.studentCount ?? 0 }}</div><div class="stat-label">覆盖学生人数</div></div>
      </div>
      <div class="stat-card amber">
        <div class="icon-wrap"><el-icon><EditPen /></el-icon></div>
        <div><div class="stat-val">{{ data.pendingGradeCount ?? 0 }}</div><div class="stat-label">待批改提交</div></div>
      </div>
      <div class="stat-card rose">
        <div class="icon-wrap"><el-icon><ChatLineSquare /></el-icon></div>
        <div><div class="stat-val">{{ data.pendingAppealCount ?? 0 }}</div><div class="stat-label">待处理成绩复核</div></div>
      </div>
    </div>

    <div class="grid" style="grid-template-columns: 1.05fr 1.25fr;">
      <div class="app-card">
        <div class="card-title"><h3>我的教学班</h3><el-button v-if="canManage" link type="primary" @click="$router.push('/teacher/assignments/new')">+ 新建作业</el-button></div>
        <div v-if="!(data.teachClasses || []).length" class="empty-tip"><el-empty description="暂无教学班" :image-size="80" /></div>
        <div v-for="tc in data.teachClasses || []" :key="tc.id" class="tc-item">
          <div class="tc-dot"></div>
          <div style="flex:1;min-width:0">
            <div class="flex items-center gap-8 flex-wrap">
              <b style="color:var(--ch-ink)">{{ tc.name }}</b>
              <el-tag size="small" effect="plain">{{ tc.semester }}</el-tag>
            </div>
            <div class="small muted mt-8">{{ tc.courseName }} · {{ tc.studentCount }} 名学生 · {{ tc.assignmentCount }} 次作业<template v-if="tc.assistantName"> · 助教 {{ tc.assistantName }}</template></div>
          </div>
          <el-button size="small" round @click="$router.push({ path: '/teacher/analytics', query: { tc: tc.id } })">学情</el-button>
          <el-button size="small" round type="primary" plain @click="$router.push({ path: '/teacher/grading', query: { tc: tc.id } })">批改</el-button>
        </div>
      </div>

      <div class="app-card">
        <div class="card-title"><h3>最近作业动态</h3><el-button link type="primary" @click="$router.push('/teacher/assignments')">全部作业 →</el-button></div>
        <div v-if="!(data.recentAssignments || []).length" class="empty-tip"><el-empty description="暂无作业" :image-size="80" /></div>
        <div v-for="a in (data.recentAssignments || []).slice(0, 6)" :key="a.id" class="asg-row" @click="$router.push(`/teacher/assignments/${a.id}`)">
          <div class="flex items-center gap-8 flex-wrap">
            <el-tag size="small" :type="asgStatusTag(a.status)" effect="light">{{ asgStatusLabel(a.status) }}</el-tag>
            <b class="asg-title">{{ a.title }}</b>
          </div>
          <div class="small muted mt-8">{{ a.courseName }} · {{ a.teachClassName }} · 截止 {{ fmtDateTime(a.deadline) }}</div>
          <div class="flex gap-8 mt-8 flex-wrap">
            <el-tag size="small" type="danger" effect="plain" v-if="a.pendingCount">待批改 {{ a.pendingCount }}</el-tag>
            <el-tag size="small" type="info" effect="plain" v-if="a.studentCount">学生 {{ a.studentCount }} 人</el-tag>
            <el-tag size="small" type="warning" effect="plain" v-if="a.allowLate">允许迟交 · 扣 {{ a.latePenalty }}%</el-tag>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getTeacherDashboard } from '../../api'
import { useUserStore } from '../../store/user'
import { fmtDateTime, asgStatusLabel, asgStatusTag, greeting } from '../../utils/format'

const store = useUserStore()
const loading = ref(true)
const data = ref({})
const canManage = computed(() => ['TEACHER', 'ADMIN'].includes(store.role))

onMounted(async () => {
  try {
    data.value = await getTeacherDashboard()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.tc-item { display: flex; align-items: center; gap: 10px; padding: 12px 0; border-bottom: 1px dashed var(--ch-border); flex-wrap: wrap; }
.tc-item:last-child { border-bottom: none; }
.tc-dot { width: 10px; height: 10px; border-radius: 50%; background: linear-gradient(135deg, #4f46e5, #34d399); box-shadow: 0 0 0 4px rgba(79, 70, 229, 0.1); flex-shrink: 0; }
.asg-row { padding: 12px 14px; border-radius: 14px; border: 1px solid transparent; cursor: pointer; transition: all 0.18s; }
.asg-row:hover { background: #f8f9ff; border-color: #e0e7ff; }
.asg-row + .asg-row { margin-top: 4px; }
.asg-title { color: var(--ch-ink); font-size: 14px; }
</style>