<template>
  <div class="shell">
    <!-- 侧边栏 -->
    <aside class="sidebar" :class="{ open: mobileOpen }">
      <div class="brand" @click="goHome">
        <div class="brand-logo">
          <span class="br-bracket">&lt;</span><span class="br-slash">/</span><span class="br-bracket">&gt;</span>
        </div>
        <div class="brand-text">
          <b>码上作业</b>
          <span>CODEHIVE</span>
        </div>
      </div>

      <div class="role-pill">
        <el-icon><component :is="roleIcon" /></el-icon>
        <span>{{ store.roleLabel }}工作台</span>
      </div>

      <nav class="menu">
        <router-link
          v-for="m in menus"
          :key="m.path"
          :to="m.path"
          class="menu-item"
          :class="{ active: activePath === m.path }"
          @click="mobileOpen = false"
        >
          <el-icon class="m-icon"><component :is="m.icon" /></el-icon>
          <span class="m-label">{{ m.label }}</span>
          <span v-if="m.path === '/notifications' && store.unread > 0" class="m-badge">{{ store.unread > 99 ? '99+' : store.unread }}</span>
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <div class="foot-card">
          <div class="foot-title">2026-2027 学年第一学期</div>
          <div class="foot-sub">江西理工大学 · 信息工程学院</div>
        </div>
      </div>
    </aside>

    <div v-if="mobileOpen" class="mask" @click="mobileOpen = false"></div>

    <!-- 主区 -->
    <div class="main">
      <header class="topbar">
        <div class="top-left">
          <button class="hamburger" @click="mobileOpen = true">
            <el-icon><Expand /></el-icon>
          </button>
          <div class="crumb">
            <span class="crumb-root">{{ store.roleLabel }}空间</span>
            <el-icon class="crumb-sep"><ArrowRight /></el-icon>
            <span class="crumb-cur">{{ route.meta.title || '页面' }}</span>
          </div>
        </div>

        <div class="top-right">
          <el-tooltip content="通知中心" placement="bottom">
            <button class="icon-btn" @click="router.push('/notifications')">
              <el-badge :value="store.unread" :hidden="!store.unread" :max="99">
                <el-icon :size="19"><Bell /></el-icon>
              </el-badge>
            </button>
          </el-tooltip>

          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <div class="avatar">{{ (store.user?.realName || 'U').slice(0, 1) }}</div>
              <div class="user-meta">
                <b>{{ store.user?.realName }}</b>
                <span>{{ store.roleLabel }}<template v-if="store.user?.className"> · {{ store.user.className }}</template></span>
              </div>
              <el-icon class="muted"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>
                  <div class="dd-user">
                    <b>{{ store.user?.realName }}</b>
                    <span>{{ store.user?.username }}<template v-if="store.user?.majorName"> · {{ store.user.majorName }}</template></span>
                  </div>
                </el-dropdown-item>
                <el-dropdown-item divided command="password"><el-icon><Lock /></el-icon>修改密码</el-dropdown-item>
                <el-dropdown-item command="logout"><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view :key="route.fullPath" />
      </main>
    </div>

    <!-- 修改密码 -->
    <el-dialog v-model="pwdVisible" title="修改密码" width="420px" :close-on-click-modal="false">
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="88px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirm">
          <el-input v-model="pwdForm.confirm" type="password" show-password placeholder="再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="submitPwd">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '../store/user'
import { changePassword } from '../api'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const mobileOpen = ref(false)

const ALL_MENUS = [
  { path: '/admin/dashboard', label: '数据驾驶舱', icon: 'DataAnalysis', roles: ['ADMIN'] },
  { path: '/admin/majors', label: '专业管理', icon: 'School', roles: ['ADMIN'] },
  { path: '/admin/classes', label: '班级管理', icon: 'Collection', roles: ['ADMIN'] },
  { path: '/admin/courses', label: '课程管理', icon: 'Reading', roles: ['ADMIN'] },
  { path: '/admin/users', label: '用户管理', icon: 'UserFilled', roles: ['ADMIN'] },
  { path: '/admin/teach-classes', label: '教学班管理', icon: 'Management', roles: ['ADMIN'] },
  { path: '/teacher/dashboard', label: '工作台', icon: 'Monitor', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] },
  { path: '/teacher/questions', label: '题库管理', icon: 'Notebook', roles: ['TEACHER', 'ADMIN'] },
  { path: '/teacher/assignments', label: '作业管理', icon: 'Document', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] },
  { path: '/teacher/grading', label: '批改中心', icon: 'EditPen', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] },
  { path: '/teacher/appeals', label: '申诉处理', icon: 'ChatLineSquare', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] },
  { path: '/teacher/analytics', label: '学情分析', icon: 'TrendCharts', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] },
  { path: '/student/dashboard', label: '首页', icon: 'Odometer', roles: ['STUDENT'] },
  { path: '/student/assignments', label: '我的作业', icon: 'Notebook', roles: ['STUDENT'] },
  { path: '/student/analytics', label: '成绩与学情', icon: 'TrendCharts', roles: ['STUDENT'] },
  { path: '/student/wrongbook', label: '错题本', icon: 'Collection', roles: ['STUDENT'] },
  { path: '/student/appeals', label: '成绩复核', icon: 'ChatDotSquare', roles: ['STUDENT'] },
  { path: '/notifications', label: '通知中心', icon: 'Bell', roles: ['ADMIN', 'TEACHER', 'ASSISTANT', 'STUDENT'] },
]

const menus = computed(() => {
  const role = store.role
  return ALL_MENUS.filter((m) => m.roles.includes(role))
})

const activePath = computed(() => {
  const cands = menus.value.map((m) => m.path).filter((p) => route.path === p || route.path.startsWith(p + '/'))
  cands.sort((a, b) => b.length - a.length)
  return cands[0] || route.path
})

const roleIcon = computed(() => ({ ADMIN: 'Setting', TEACHER: 'Reading', ASSISTANT: 'Opportunity', STUDENT: 'School' }[store.role] || 'User'))

function goHome() {
  router.push(store.homePath)
}

// 修改密码
const pwdVisible = ref(false)
const pwdLoading = ref(false)
const pwdFormRef = ref(null)
const pwdForm = ref({ oldPassword: '', newPassword: '', confirm: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' },
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        if (value !== pwdForm.value.newPassword) cb(new Error('两次输入的密码不一致'))
        else cb()
      },
      trigger: 'blur',
    },
  ],
}

async function submitPwd() {
  if (!(await pwdFormRef.value.validate().catch(() => false))) return
  pwdLoading.value = true
  try {
    await changePassword({ oldPassword: pwdForm.value.oldPassword, newPassword: pwdForm.value.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    pwdVisible.value = false
    store.logout()
    router.push('/login')
  } finally {
    pwdLoading.value = false
  }
}

function onCommand(cmd) {
  if (cmd === 'password') {
    pwdForm.value = { oldPassword: '', newPassword: '', confirm: '' }
    pwdVisible.value = true
  } else if (cmd === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '退出登录', { type: 'warning', confirmButtonText: '退出', cancelButtonText: '取消' })
      .then(() => {
        store.logout()
        router.push('/login')
      })
      .catch(() => {})
  }
}

let timer = null
let onResize = null
onMounted(() => {
  store.refreshUnread()
  timer = setInterval(() => store.refreshUnread(), 30000)
  onResize = () => { if (window.innerWidth > 768) mobileOpen.value = false }
  window.addEventListener('resize', onResize)
})
onBeforeUnmount(() => {
  clearInterval(timer)
  window.removeEventListener('resize', onResize)
})
</script>

<style scoped>
.shell { display: flex; min-height: 100vh; }

.sidebar {
  width: var(--ch-sidebar-w);
  flex-shrink: 0;
  position: fixed;
  left: 0; top: 0; bottom: 0;
  z-index: 30;
  display: flex;
  flex-direction: column;
  padding: 22px 14px 16px;
  color: #e2e8f0;
  background: linear-gradient(180deg, #1e1b4b 0%, #27236b 40%, #312e81 100%);
  box-shadow: 6px 0 24px rgba(30, 27, 75, 0.18);
  transition: transform 0.25s ease;
}

.sidebar::before {
  content: '';
  position: absolute;
  width: 220px; height: 220px;
  border-radius: 50%;
  top: -90px; right: -90px;
  background: radial-gradient(circle, rgba(52, 211, 153, 0.25), transparent 70%);
  pointer-events: none;
}

.brand {
  display: flex; align-items: center; gap: 11px;
  padding: 0 6px 18px;
  cursor: pointer;
  position: relative;
}

.brand-logo {
  width: 42px; height: 42px;
  border-radius: 13px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);
  border: 1px solid rgba(255, 255, 255, 0.18);
  display: flex; align-items: center; justify-content: center;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-weight: 800; font-size: 17px;
  box-shadow: 0 8px 18px rgba(79, 70, 229, 0.45);
}
.br-slash { color: #34d399; }
.brand-text b { display: block; font-size: 17px; letter-spacing: 1px; color: #fff; }
.brand-text span { display: block; font-size: 10px; letter-spacing: 2.2px; color: #a5b4fc; margin-top: 2px; }

.role-pill {
  display: flex; align-items: center; gap: 7px;
  font-size: 12px;
  color: #c7d2fe;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 10px;
  padding: 7px 11px;
  margin: 0 2px 14px;
}

.menu { flex: 1; display: flex; flex-direction: column; gap: 4px; overflow-y: auto; padding: 2px; }
.menu-item {
  display: flex; align-items: center; gap: 11px;
  padding: 11px 12px;
  border-radius: 12px;
  color: #cbd5e1;
  font-size: 13.5px;
  transition: all 0.18s ease;
  position: relative;
}
.menu-item:hover { background: rgba(255, 255, 255, 0.08); color: #fff; }
.menu-item.active {
  background: linear-gradient(90deg, rgba(79, 70, 229, 0.95), rgba(124, 58, 237, 0.82));
  color: #fff;
  font-weight: 600;
  box-shadow: 0 8px 18px rgba(30, 27, 75, 0.4);
}
.menu-item.active::before {
  content: '';
  position: absolute; left: -4px; top: 50%; transform: translateY(-50%);
  width: 4px; height: 18px; border-radius: 4px;
  background: #34d399;
}
.m-icon { font-size: 17px; }
.m-label { flex: 1; }
.m-badge {
  background: #f43f5e; color: #fff; font-size: 11px; font-weight: 700;
  min-width: 20px; height: 20px; padding: 0 6px; border-radius: 999px;
  display: inline-flex; align-items: center; justify-content: center;
}

.sidebar-foot { padding-top: 12px; }
.foot-card {
  border-radius: 13px;
  padding: 11px 12px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.08);
}
.foot-title { font-size: 12px; color: #e0e7ff; font-weight: 600; }
.foot-sub { font-size: 11px; color: #94a3b8; margin-top: 3px; }

.main { flex: 1; margin-left: var(--ch-sidebar-w); min-width: 0; display: flex; flex-direction: column; min-height: 100vh; }

.topbar {
  height: 64px;
  position: sticky; top: 0; z-index: 20;
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 26px;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(14px);
  border-bottom: 1px solid rgba(226, 232, 240, 0.8);
}

.top-left { display: flex; align-items: center; gap: 12px; min-width: 0; }
.hamburger { display: none; border: none; background: #eef2ff; color: #4338ca; width: 36px; height: 36px; border-radius: 10px; align-items: center; justify-content: center; cursor: pointer; }

.crumb { display: flex; align-items: center; gap: 6px; font-size: 13.5px; white-space: nowrap; overflow: hidden; }
.crumb-root { color: var(--ch-text-3); }
.crumb-sep { color: #cbd5e1; font-size: 12px; }
.crumb-cur { font-weight: 700; color: var(--ch-ink); }

.top-right { display: flex; align-items: center; gap: 14px; }
.icon-btn {
  border: 1px solid #e6e9f2; background: #fff; color: #475569;
  width: 40px; height: 40px; border-radius: 12px;
  display: Flex; align-items: center; justify-content: center; cursor: pointer;
  transition: all 0.18s;
}
.icon-btn:hover { border-color: #c7d2fe; color: #4f46e5; background: #f5f3ff; }

.user-chip { display: flex; align-items: center; gap: 9px; cursor: pointer; padding: 4px 6px 4px 4px; border-radius: 12px; transition: background 0.15s; }
.user-chip:hover { background: #f1f5f9; }
.avatar {
  width: 36px; height: 36px; border-radius: 11px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);
  color: #fff; font-weight: 700; font-size: 15px;
  display: flex; align-items: center; justify-content: center;
}
.user-meta { line-height: 1.25; }
.user-meta b { display: block; font-size: 13px; color: var(--ch-ink); }
.user-meta span { font-size: 11.5px; color: var(--ch-text-3); }
.dd-user { line-height: 1.4; padding: 2px 0; }
.dd-user b { display: block; color: var(--ch-ink); }
.dd-user span { font-size: 12px; color: var(--ch-text-3); }

.content { padding: 22px 26px 36px; flex: 1; max-width: 1480px; width: 100%; margin: 0 auto; }

.mask { display: none; }

@media (max-width: 768px) {
  .sidebar { transform: translateX(-105%); }
  .sidebar.open { transform: translateX(0); }
  .main { margin-left: 0; }
  .hamburger { display: inline-flex; }
  .mask { display: block; position: fixed; inset: 0; background: rgba(15, 23, 42, 0.45); z-index: 25; }
  .topbar { padding: 0 14px; }
  .content { padding: 16px 12px 28px; }
  .user-meta { display: none; }
  .crumb-root, .crumb-sep { display: none; }
}
</style>