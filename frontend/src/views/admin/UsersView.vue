<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>用户管理</h2>
        <p>统一管理管理员、教师、助教与学生账号；支持按角色、专业、班级与关键字筛选</p>
      </div>
      <div class="actions">
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>&nbsp;新增用户</el-button>
      </div>
    </div>

    <div class="app-card">
      <div class="toolbar">
        <el-radio-group v-model="query.role" @change="load">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="STUDENT">学生</el-radio-button>
          <el-radio-button value="TEACHER">教师</el-radio-button>
          <el-radio-button value="ASSISTANT">助教</el-radio-button>
          <el-radio-button value="ADMIN">管理员</el-radio-button>
        </el-radio-group>
        <el-select v-model="query.majorId" placeholder="全部专业" clearable style="width:170px" @change="onMajorChange">
          <el-option v-for="m in options.majors" :key="m.id" :label="m.name" :value="m.id" />
        </el-select>
        <el-select v-model="query.classId" placeholder="全部班级" clearable style="width:140px" :disabled="!query.majorId" @change="load">
          <el-option v-for="c in classOptions" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-input v-model.trim="query.keyword" placeholder="姓名 / 用户名 / 学号 / 工号" clearable style="width:230px" @keyup.enter="load" @clear="load">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button @click="load">查询</el-button>
        <span class="small muted" style="margin-left:auto;">共 {{ users.length }} 人</span>
      </div>

      <div class="table-scroll">
        <el-table :data="users" stripe v-loading="loading">
          <el-table-column label="用户" min-width="170">
            <template #default="{ row }">
              <div class="flex items-center gap-8">
                <div class="mini-avatar" :class="row.role.toLowerCase()">{{ (row.realName || '?').slice(0, 1) }}</div>
                <div>
                  <b style="display:block;color:var(--ch-ink)">{{ row.realName }}</b>
                  <span class="small muted">{{ row.username }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="roleTag(row.role)" effect="light">{{ roleLabel(row.role) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="学号 / 工号" width="140">
            <template #default="{ row }">{{ row.studentNo || row.staffNo || '—' }}</template>
          </el-table-column>
          <el-table-column prop="majorName" label="专业" min-width="150">
            <template #default="{ row }">{{ row.majorName || '—' }}</template>
          </el-table-column>
          <el-table-column prop="className" label="班级" width="100">
            <template #default="{ row }">{{ row.className || (row.title || '—') }}</template>
          </el-table-column>
          <el-table-column label="联系方式" min-width="180">
            <template #default="{ row }">
              <div class="small muted">{{ row.phone || '—' }}</div>
              <div class="small muted">{{ row.email || '' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.status === 1"
                :disabled="row.id === store.user?.id"
                inline-prompt
                active-text="启用"
                inactive-text="禁用"
                @change="(v) => toggleStatus(row, v)"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="170" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="warning" @click="resetPwd(row)">重置密码</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑用户' : '新增用户'" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <div class="grid" style="grid-template-columns:repeat(2,minmax(0,1fr));gap:0 14px;">
          <el-form-item label="角色" prop="role">
            <el-select v-model="form.role" style="width:100%" :disabled="!!form.id" @change="onRoleChange">
              <el-option label="学生" value="STUDENT" />
              <el-option label="教师" value="TEACHER" />
              <el-option label="助教" value="ASSISTANT" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model.trim="form.realName" placeholder="请输入姓名" />
          </el-form-item>
          <el-form-item label="用户名" prop="username">
            <el-input v-model.trim="form.username" :disabled="!!form.id" placeholder="登录账号" />
          </el-form-item>
          <el-form-item v-if="!form.id" label="初始密码" prop="password">
            <el-input v-model="form.password" placeholder="默认 123456" />
          </el-form-item>
          <el-form-item v-if="form.role === 'STUDENT'" label="学号" prop="studentNo">
            <el-input v-model.trim="form.studentNo" placeholder="学号" />
          </el-form-item>
          <el-form-item v-else label="工号" prop="staffNo">
            <el-input v-model.trim="form.staffNo" placeholder="工号" />
          </el-form-item>
          <el-form-item v-if="form.role !== 'ADMIN'" label="所属专业" prop="majorId">
            <el-select v-model="form.majorId" style="width:100%" @change="form.classId = null">
              <el-option v-for="m in options.majors" :key="m.id" :label="m.name" :value="m.id" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="form.role === 'STUDENT'" label="所属班级" prop="classId">
            <el-select v-model="form.classId" style="width:100%" :disabled="!form.majorId">
              <el-option v-for="c in formClasses" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="form.role === 'STUDENT'" label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="['TEACHER', 'ASSISTANT'].includes(form.role)" label="职称" prop="title">
            <el-input v-model.trim="form.title" placeholder="如 讲师 / 副教授" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model.trim="form.phone" placeholder="手机号" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model.trim="form.email" placeholder="邮箱" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listUsers, createUser, updateUser, updateUserStatus, resetUserPassword } from '../../api'
import { useUserStore } from '../../store/user'

const store = useUserStore()
const options = ref({ majors: [], classes: [] })
const users = ref([])
const loading = ref(false)
const visible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const query = reactive({ role: '', majorId: null, classId: null, keyword: '' })

const emptyForm = () => ({
  id: null, username: '', password: '123456', realName: '', role: 'STUDENT', studentNo: '', staffNo: '',
  gender: 1, email: '', phone: '', majorId: null, classId: null, title: '', status: 1,
})
const form = reactive(emptyForm())

const classOptions = computed(() => options.value.classes.filter((c) => c.majorId === query.majorId))
const formClasses = computed(() => options.value.classes.filter((c) => c.majorId === form.majorId))

const rules = {
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  majorId: [{ required: true, message: '请选择专业', trigger: 'change' }],
  classId: [{ required: true, message: '请选择班级', trigger: 'change' }],
}

const roleLabel = (r) => ({ ADMIN: '管理员', TEACHER: '教师', ASSISTANT: '助教', STUDENT: '学生' }[r] || r)
const roleTag = (r) => ({ ADMIN: 'danger', TEACHER: 'primary', ASSISTANT: 'warning', STUDENT: 'success' }[r] || 'info')

async function loadOptions() {
  const { getAdminOptions } = await import('../../api')
  const data = await getAdminOptions()
  options.value = { majors: data.majors || [], classes: data.classes || [] }
}

async function load() {
  loading.value = true
  try {
    const params = {}
    if (query.role) params.role = query.role
    if (query.majorId) params.majorId = query.majorId
    if (query.classId) params.classId = query.classId
    if (query.keyword) params.keyword = query.keyword
    users.value = await listUsers(params)
  } finally {
    loading.value = false
  }
}

function onMajorChange() {
  query.classId = null
  load()
}

function openCreate() {
  Object.assign(form, emptyForm())
  if (query.role) form.role = query.role
  visible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    ...emptyForm(),
    id: row.id, username: row.username, realName: row.realName, role: row.role,
    studentNo: row.studentNo || '', staffNo: row.staffNo || '', gender: row.gender || 1,
    email: row.email || '', phone: row.phone || '', majorId: row.majorId || null,
    classId: row.classId || null, title: row.title || '', status: row.status,
  })
  visible.value = true
}

function onRoleChange() {
  form.classId = null
  form.studentNo = ''
  form.staffNo = ''
}

async function save() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const payload = {
      username: form.username, realName: form.realName, role: form.role,
      studentNo: form.role === 'STUDENT' ? form.studentNo : null,
      staffNo: form.role !== 'STUDENT' ? form.staffNo : null,
      gender: form.gender, email: form.email, phone: form.phone,
      majorId: form.role === 'ADMIN' ? null : form.majorId,
      classId: form.role === 'STUDENT' ? form.classId : null,
      title: ['TEACHER', 'ASSISTANT'].includes(form.role) ? form.title : null,
      status: form.status,
    }
    if (form.id) {
      await updateUser(form.id, payload)
    } else {
      await createUser({ ...payload, password: form.password || '123456' })
    }
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row, val) {
  await updateUserStatus(row.id, val ? 1 : 0)
  row.status = val ? 1 : 0
  ElMessage.success(val ? '已启用' : '已禁用')
}

function resetPwd(row) {
  ElMessageBox.confirm(`确定将「${row.realName}」的密码重置为 123456 吗？`, '重置密码', { type: 'warning' })
    .then(async () => {
      await resetUserPassword(row.id)
      ElMessage.success('密码已重置为 123456')
    })
    .catch(() => {})
}

onMounted(async () => {
  await loadOptions()
  load()
})
</script>

<style scoped>
.mini-avatar {
  width: 34px; height: 34px; border-radius: 10px; color: #fff; font-weight: 700;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
}
.mini-avatar.student { background: linear-gradient(135deg, #10b981, #34d399); }
.mini-avatar.teacher { background: linear-gradient(135deg, #4f46e5, #7c3aed); }
.mini-avatar.assistant { background: linear-gradient(135deg, #f59e0b, #fbbf24); }
.mini-avatar.admin { background: linear-gradient(135deg, #f43f5e, #fb7185); }
</style>