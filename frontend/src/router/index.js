// 常用业务路由与角色守卫
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { public: true, title: '登录' } },
  { path: '/register', name: 'register', component: () => import('../views/RegisterView.vue'), meta: { public: true, title: '学生注册' } },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    children: [
      { path: '', redirect: '/portal' },
      // 管理员
      { path: 'admin/dashboard', component: () => import('../views/admin/DashboardView.vue'), meta: { title: '数据驾驶舱', roles: ['ADMIN'] } },
      { path: 'admin/majors', component: () => import('../views/admin/MajorsView.vue'), meta: { title: '专业管理', roles: ['ADMIN'] } },
      { path: 'admin/classes', component: () => import('../views/admin/ClassesView.vue'), meta: { title: '班级管理', roles: ['ADMIN'] } },
      { path: 'admin/courses', component: () => import('../views/admin/CoursesView.vue'), meta: { title: '课程管理', roles: ['ADMIN'] } },
      { path: 'admin/users', component: () => import('../views/admin/UsersView.vue'), meta: { title: '用户管理', roles: ['ADMIN'] } },
      { path: 'admin/teach-classes', component: () => import('../views/admin/TeachClassesView.vue'), meta: { title: '教学班管理', roles: ['ADMIN'] } },
      // 教师 / 助教
      { path: 'teacher/dashboard', component: () => import('../views/teacher/DashboardView.vue'), meta: { title: '教师工作台', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] } },
      { path: 'teacher/questions', component: () => import('../views/teacher/QuestionsView.vue'), meta: { title: '题库管理', roles: ['TEACHER', 'ADMIN'] } },
      { path: 'teacher/assignments', component: () => import('../views/teacher/AssignmentsView.vue'), meta: { title: '作业管理', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] } },
      { path: 'teacher/assignments/new', component: () => import('../views/teacher/AssignmentEditView.vue'), meta: { title: '新建作业', roles: ['TEACHER', 'ADMIN'] } },
      { path: 'teacher/assignments/:id/edit', component: () => import('../views/teacher/AssignmentEditView.vue'), meta: { title: '编辑作业', roles: ['TEACHER', 'ADMIN'] } },
      { path: 'teacher/assignments/:id', component: () => import('../views/teacher/AssignmentDetailView.vue'), meta: { title: '作业详情', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] } },
      { path: 'teacher/grading', component: () => import('../views/teacher/GradingCenterView.vue'), meta: { title: '批改中心', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] } },
      { path: 'teacher/submissions/:id', component: () => import('../views/teacher/GradeSubmissionView.vue'), meta: { title: '作业批改', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] } },
      { path: 'teacher/appeals', component: () => import('../views/teacher/AppealsView.vue'), meta: { title: '申诉处理', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] } },
      { path: 'teacher/analytics', component: () => import('../views/teacher/AnalyticsView.vue'), meta: { title: '学情分析', roles: ['TEACHER', 'ASSISTANT', 'ADMIN'] } },
      // 学生
      { path: 'student/dashboard', component: () => import('../views/student/DashboardView.vue'), meta: { title: '首页', roles: ['STUDENT'] } },
      { path: 'student/assignments', component: () => import('../views/student/AssignmentsView.vue'), meta: { title: '我的作业', roles: ['STUDENT'] } },
      { path: 'student/assignments/:id', component: () => import('../views/student/ExamView.vue'), meta: { title: '作业详情', roles: ['STUDENT'] } },
      { path: 'student/analytics', component: () => import('../views/student/AnalyticsView.vue'), meta: { title: '成绩与学情', roles: ['STUDENT'] } },
      { path: 'student/wrongbook', component: () => import('../views/student/WrongBookView.vue'), meta: { title: '错题本', roles: ['STUDENT'] } },
      { path: 'student/appeals', component: () => import('../views/student/AppealsView.vue'), meta: { title: '成绩复核', roles: ['STUDENT'] } },
      // 通用
      { path: 'notifications', component: () => import('../views/NotificationsView.vue'), meta: { title: '通知中心' } },
    ],
  },
  { path: '/portal', name: 'portal', component: () => import('../views/PortalView.vue') },
  { path: '/:pathMatch(.*)*', redirect: '/portal' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach((to) => {
  const token = localStorage.getItem('codehive_token')
  let user = null
  try { user = JSON.parse(localStorage.getItem('codehive_user') || 'null') } catch (e) { user = null }

  if (to.meta.public) {
    if (token && user && (to.path === '/login' || to.path === '/register')) {
      return user.role === 'ADMIN' ? '/admin/dashboard' : (user.role === 'STUDENT' ? '/student/dashboard' : '/teacher/dashboard')
    }
    return true
  }
  if (!token) return '/login'
  if (to.meta.roles && user && !to.meta.roles.includes(user.role)) {
    return '/portal'
  }
  return true
})

export default router