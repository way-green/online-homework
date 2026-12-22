<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>通知中心</h2>
        <p>作业发布、批改完成、成绩更新与申诉处理结果都会在这里通知你</p>
      </div>
      <div class="actions">
        <el-button :disabled="!unread" @click="readAll"><el-icon><Check /></el-icon>&nbsp;全部标为已读</el-button>
        <el-button @click="load"><el-icon><Refresh /></el-icon></el-button>
      </div>
    </div>

    <div class="app-card">
      <div class="flex gap-8 flex-wrap" style="margin-bottom:14px;">
        <el-tag :type="tab === '' ? 'primary' : 'info'" effect="light" round style="cursor:pointer" @click="tab = ''">全部 {{ list.length }}</el-tag>
        <el-tag :type="tab === 'unread' ? 'danger' : 'info'" effect="light" round style="cursor:pointer" @click="tab = 'unread'">未读 {{ unread }}</el-tag>
      </div>

      <el-empty v-if="!filtered.length && !loading" :description="tab === 'unread' ? '没有未读通知' : '暂无通知'" :image-size="90" />

      <div v-for="n in filtered" :key="n.id" class="notice-item" :class="{ unread: !n.isRead }" @click="open(n)">
        <div class="notice-icon" :style="{ background: typeStyle(n.type).bg, color: typeStyle(n.type).fg }">
          <el-icon><component :is="typeStyle(n.type).icon" /></el-icon>
        </div>
        <div style="flex:1;min-width:0">
          <div class="flex items-center gap-8 flex-wrap">
            <b class="notice-title">{{ n.title }}</b>
            <span v-if="!n.isRead" class="dot"></span>
          </div>
          <div class="notice-content">{{ n.content }}</div>
          <div class="small muted mt-8">{{ fmtDateTime(n.createdAt, true) }} · {{ typeLabel(n.type) }}</div>
        </div>
        <el-button v-if="n.type === 'ASSIGNMENT' && store.role === 'STUDENT'" size="small" round type="primary" plain @click.stop="goAssignment(n)">去查看</el-button>
        <el-button v-if="n.type === 'ASSIGNMENT' && store.role !== 'STUDENT'" size="small" round plain @click.stop="goAssignment(n)">查看</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listNotifications, markNotificationRead, markAllNotificationsRead, getStudentAssignments } from '../api'
import { useUserStore } from '../store/user'
import { fmtDateTime } from '../utils/format'

const router = useRouter()
const store = useUserStore()
const loading = ref(true)
const list = ref([])
const unread = ref(0)
const tab = ref('')

const filtered = computed(() => list.value.filter((n) => tab.value !== 'unread' || !n.isRead))

function typeStyle(t) {
  const map = {
    GRADE: { icon: 'Medal', bg: '#ecfdf5', fg: '#059669', label: '批改通知' },
    ASSIGNMENT: { icon: 'Document', bg: '#eef2ff', fg: '#4f46e5', label: '作业发布' },
    APPEAL: { icon: 'ChatLineSquare', bg: '#fff7ed', fg: '#d97706', label: '成绩复核' },
    APPEAL_RESULT: { icon: 'ChatDotSquare', bg: '#fdf2f8', fg: '#db2777', label: '复核结果' },
  }
  return map[t] || { icon: 'Bell', bg: '#f1f5f9', fg: '#64748b', label: '系统通知' }
}
const typeLabel = (t) => typeStyle(t).label

async function load() {
  loading.value = true
  try {
    const data = await listNotifications()
    list.value = data.list || []
    unread.value = data.unread ?? list.value.filter((n) => !n.isRead).length
    store.unread = unread.value
  } finally {
    loading.value = false
  }
}

async function open(n) {
  if (!n.isRead) {
    try {
      await markNotificationRead(n.id)
      n.isRead = 1
      unread.value = Math.max(0, unread.value - 1)
      store.unread = unread.value
    } catch (e) { /* ignore */ }
  }
}

async function readAll() {
  await markAllNotificationsRead()
  list.value.forEach((n) => { n.isRead = 1 })
  unread.value = 0
  store.unread = 0
  ElMessage.success('已全部标为已读')
}

async function goAssignment(n) {
  const m = n.title.match(/《(.+)》/)
  const title = m ? m[1] : ''
  if (store.role === 'STUDENT') {
    const asgs = await getStudentAssignments()
    const hit = asgs.find((a) => a.title === title)
    if (hit) router.push(`/student/assignments/${hit.id}`)
    else router.push('/student/assignments')
  } else {
    router.push('/teacher/assignments')
  }
}

onMounted(load)
</script>

<style scoped>
.notice-item {
  display: flex; align-items: flex-start; gap: 14px; padding: 14px 14px; border-radius: 14px; cursor: pointer;
  transition: all 0.18s; border: 1px solid transparent;
}
.notice-item + .notice-item { margin-top: 4px; }
.notice-item:hover { background: #f8f9ff; border-color: #e0e7ff; }
.notice-item.unread { background: #fbfaff; border-color: #ede9fe; }
.notice-icon { width: 42px; height: 42px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 19px; flex-shrink: 0; }
.notice-title { color: var(--ch-ink); font-size: 14px; }
.notice-item.unread .notice-title { font-weight: 800; }
.notice-content { color: #475569; font-size: 13px; line-height: 1.7; margin-top: 4px; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #f43f5e; display: inline-block; }
</style>