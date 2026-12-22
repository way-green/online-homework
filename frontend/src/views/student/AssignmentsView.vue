<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>我的作业</h2>
        <p>查看老师布置的全部作业，按时完成并提交；已批改的作业可查看答案、解析与得分</p>
      </div>
      <div class="actions">
        <el-input v-model.trim="keyword" placeholder="搜索作业或课程" clearable style="width:220px">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>
    </div>

    <div class="app-card tight">
      <el-radio-group v-model="tab">
        <el-radio-button value="ALL">全部（{{ list.length }}）</el-radio-button>
        <el-radio-button value="TODO">待完成（{{ count.todo }}）</el-radio-button>
        <el-radio-button value="SUBMITTED">待批改（{{ count.submitted }}）</el-radio-button>
        <el-radio-button value="GRADED">已批改（{{ count.graded }}）</el-radio-button>
        <el-radio-button value="CLOSED">已截止（{{ count.closed }}）</el-radio-button>
      </el-radio-group>
    </div>

    <el-empty v-if="!filtered.length && !loading" description="没有符合条件的作业" :image-size="90" />

    <div class="grid grid-2">
      <div v-for="a in filtered" :key="a.id" class="asg-card" @click="go(a)">
        <div class="asg-top">
          <div class="flex items-center gap-8 flex-wrap">
            <span class="course-badge">{{ a.courseCode }}</span>
            <span class="small muted">{{ a.courseName }}</span>
            <el-tag v-if="a.allowLate" type="warning" size="small" effect="plain">可迟交·扣{{ a.latePenalty }}%</el-tag>
          </div>
          <el-tag :type="statusOf(a).tag" effect="light">{{ statusOf(a).label }}</el-tag>
        </div>
        <h3 class="asg-name">{{ a.title }}</h3>
        <p class="asg-desc">{{ a.description || '暂无说明' }}</p>
        <div class="asg-meta">
          <span><el-icon><User /></el-icon>{{ a.teacherName }}老师</span>
          <span><el-icon><Document /></el-icon>{{ a.questionCount }} 题 · {{ a.totalScore }} 分</span>
          <span><el-icon><Clock /></el-icon>截止 {{ fmtDateTime(a.deadline) }}</span>
        </div>
        <div class="asg-foot">
          <template v-if="a.displayStatus === 'GRADED'">
            <div class="grade-inline">
              <span class="small muted">最终得分</span>
              <b class="score-big" style="font-size:24px">{{ a.myScore }}</b>
              <span class="small muted">/ {{ a.totalScore }}</span>
              <el-tag v-if="a.myLate" type="danger" size="small" effect="light">迟交</el-tag>
            </div>
            <el-button type="primary" plain round size="small">查看结果 →</el-button>
          </template>
          <template v-else-if="a.displayStatus === 'SUBMITTED'">
            <span class="small muted">已提交，等待老师批改…客观题得分 {{ a.myScore ?? '—' }}，主观题待评分</span>
            <el-button round size="small" @click.stop="go(a)">查看作答 →</el-button>
          </template>
          <template v-else-if="a.displayStatus === 'UPCOMING'">
            <span class="small muted">将于 {{ fmtDateTime(a.startTime) }} 开放作答</span>
            <el-button round size="small" disabled>未开始</el-button>
          </template>
          <template v-else-if="a.displayStatus === 'TODO'">
            <span class="small" :style="{ color: remainColor(a.deadline), fontWeight: 600 }"><el-icon><Timer /></el-icon> {{ remainText(a.deadline) }}</span>
            <el-button type="primary" round size="small">{{ a.submissionStatus === 'DRAFT' ? '继续作答 →' : '开始作答 →' }}</el-button>
          </template>
          <template v-else>
            <span class="small muted">已截止，未提交</span>
            <el-button round size="small" disabled>不可作答</el-button>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getStudentAssignments } from '../../api'
import { fmtDateTime, studentStatusInfo, fmtSeconds } from '../../utils/format'

const router = useRouter()
const loading = ref(true)
const list = ref([])
const tab = ref('ALL')
const keyword = ref('')

function statusOf(a) { return studentStatusInfo(a) }

const count = computed(() => {
  const c = { todo: 0, submitted: 0, graded: 0, closed: 0 }
  for (const a of list.value) {
    const ds = a.displayStatus
    if (ds === 'GRADED') c.graded++
    else if (ds === 'SUBMITTED') c.submitted++
    else if (ds === 'TODO' || ds === 'UPCOMING') c.todo++
    else c.closed++
  }
  return c
})

const filtered = computed(() => {
  const k = keyword.value.toLowerCase()
  return list.value.filter((a) => {
    if (k && !(a.title.toLowerCase().includes(k) || (a.courseName || '').toLowerCase().includes(k))) return false
    const ds = a.displayStatus
    if (tab.value === 'ALL') return true
    if (tab.value === 'TODO') return ds === 'TODO' || ds === 'UPCOMING'
    if (tab.value === 'SUBMITTED') return ds === 'SUBMITTED'
    if (tab.value === 'GRADED') return ds === 'GRADED'
    if (tab.value === 'CLOSED') return ds === 'CLOSED' || ds === 'EXPIRED'
    return true
  })
})

function remainMs(deadline) { return new Date(String(deadline).replace(' ', 'T')).getTime() - Date.now() }
function remainText(deadline) {
  const ms = remainMs(deadline)
  if (ms <= 0) return '已超过截止时间，可迟交（将按比例扣分）'
  return '距截止 ' + fmtSeconds(Math.floor(ms / 1000))
}
function remainColor(deadline) {
  const ms = remainMs(deadline)
  if (ms <= 0) return '#e11d48'
  if (ms < 2 * 86400000) return '#d97706'
  return '#059669'
}

function go(a) {
  if (a.displayStatus === 'UPCOMING') return
  if ((a.displayStatus === 'CLOSED' || a.displayStatus === 'EXPIRED') && a.submissionStatus !== 'DRAFT') return
  router.push(`/student/assignments/${a.id}`)
}

onMounted(async () => {
  try {
    list.value = await getStudentAssignments()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.asg-card {
  background: #fff; border-radius: var(--ch-radius); padding: 20px; cursor: pointer;
  border: 1px solid rgba(99, 102, 241, 0.08); box-shadow: var(--ch-shadow);
  display: flex; flex-direction: column; transition: all 0.2s ease;
}
.asg-card:hover { transform: translateY(-3px); box-shadow: 0 16px 36px rgba(30, 41, 90, 0.1); border-color: #c7d2fe; }
.asg-top { display: flex; justify-content: space-between; align-items: center; gap: 8px; flex-wrap: wrap; }
.course-badge {
  font-family: 'JetBrains Mono', Consolas, monospace; font-size: 11.5px; font-weight: 700;
  color: #4f46e5; background: #eef2ff; padding: 3px 8px; border-radius: 7px;
}
.asg-name { margin: 12px 0 6px; font-size: 17px; color: var(--ch-ink); font-weight: 700; line-height: 1.45; }
.asg-desc {
  margin: 0; color: var(--ch-text-2); font-size: 13px; line-height: 1.7; min-height: 44px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.asg-meta { display: flex; flex-wrap: wrap; gap: 8px 16px; margin-top: 14px; font-size: 12.5px; color: var(--ch-text-2); }
.asg-meta span { display: inline-flex; align-items: center; gap: 4px; }
.asg-meta .el-icon { color: #6366f1; }
.asg-foot {
  display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap;
  margin-top: 16px; padding-top: 14px; border-top: 1px dashed var(--ch-border);
}
.grade-inline { display: flex; align-items: baseline; gap: 6px; }
</style>