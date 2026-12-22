<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>教学班管理</h2>
        <p>教学班 = 课程 + 学期 + 任课教师 + 助教 + 行政班；创建后自动把所选行政班学生纳入名单</p>
      </div>
      <div class="actions">
        <el-input v-model.trim="keyword" placeholder="搜索教学班名称 / 编号" clearable style="width:220px" />
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>&nbsp;新建教学班</el-button>
      </div>
    </div>

    <div class="grid grid-2">
      <div v-for="tc in filtered" :key="tc.id" class="app-card tc-card">
        <div class="flex justify-between items-start gap-12">
          <div style="min-width:0">
            <div class="flex items-center gap-8 flex-wrap">
              <span class="tc-code">{{ tc.code }}</span>
              <el-tag size="small" effect="plain">{{ tc.semester }}</el-tag>
              <el-tag size="small" :type="tc.status === 1 ? 'success' : 'info'" effect="light">{{ tc.status === 1 ? '进行中' : '已归档' }}</el-tag>
            </div>
            <h3 class="tc-name">{{ tc.name }}</h3>
            <div class="small muted">{{ tc.courseName }}（{{ tc.courseCode }}） · {{ tc.credit }} 学分</div>
          </div>
          <el-dropdown trigger="click" @command="(cmd) => onCmd(cmd, tc)">
            <el-button circle size="small"><el-icon><MoreFilled /></el-icon></el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="roster"><el-icon><User /></el-icon>查看名单</el-dropdown-item>
                <el-dropdown-item command="edit"><el-icon><Edit /></el-icon>编辑教学班</el-dropdown-item>
                <el-dropdown-item command="delete" divided><el-icon><Delete /></el-icon>删除教学班</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>

        <div class="tc-info">
          <div><el-icon><Reading /></el-icon><span>任课教师：{{ tc.teacherName }}</span></div>
          <div><el-icon><Opportunity /></el-icon><span>助教：{{ tc.assistantName || '未配置' }}</span></div>
          <div><el-icon><UserFilled /></el-icon><span>学生 {{ tc.studentCount ?? 0 }} 人 · 作业 {{ tc.assignmentCount ?? 0 }} 次</span></div>
        </div>

        <div class="flex gap-8 flex-wrap mt-12">
          <el-tag v-for="cid in tc.clazzIds || []" :key="cid" effect="plain" round size="small">{{ className(cid) }}</el-tag>
          <el-tag v-if="!(tc.clazzIds || []).length" type="info" effect="plain" round size="small">未关联行政班</el-tag>
        </div>
      </div>
    </div>

    <el-empty v-if="!filtered.length && !loading" description="暂无教学班" />

    <!-- 新建/编辑 -->
    <el-dialog v-model="visible" :title="form.id ? '编辑教学班' : '新建教学班'" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="教学班编号" prop="code"><el-input v-model.trim="form.code" placeholder="如 TC2026-CS201-01" /></el-form-item>
        <el-form-item label="教学班名称" prop="name"><el-input v-model.trim="form.name" placeholder="如 数据结构与算法（计科2301-2302）" /></el-form-item>
        <div class="grid" style="grid-template-columns:repeat(2,minmax(0,1fr));gap:0 12px;">
          <el-form-item label="课程" prop="courseId">
            <el-select v-model="form.courseId" style="width:100%" placeholder="请选择课程">
              <el-option v-for="c in options.courses" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="学期" prop="semester">
            <el-select v-model="form.semester" style="width:100%">
              <el-option label="2026-2027-1" value="2026-2027-1" />
              <el-option label="2025-2026-2" value="2025-2026-2" />
              <el-option label="2025-2026-1" value="2025-2026-1" />
            </el-select>
          </el-form-item>
          <el-form-item label="任课教师" prop="teacherId">
            <el-select v-model="form.teacherId" style="width:100%" placeholder="请选择教师">
              <el-option v-for="t in options.teachers" :key="t.id" :label="`${t.realName}（${t.title || '教师'}）`" :value="t.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="助教">
            <el-select v-model="form.assistantId" style="width:100%" placeholder="可选" clearable>
              <el-option v-for="t in options.assistants" :key="t.id" :label="t.realName" :value="t.id" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="行政班">
          <el-select v-model="form.clazzIds" multiple placeholder="选择包含的行政班（可多选）" style="width:100%">
            <el-option v-for="c in options.classes" :key="c.id" :label="`${c.name}（${c.majorName} · ${c.studentCount ?? 0}人）`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">进行中</el-radio>
            <el-radio :value="0">已归档</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 名单管理 -->
    <el-dialog v-model="rosterVisible" :title="`学生名单 · ${rosterTc?.name || ''}`" width="680px">
      <div class="toolbar">
        <el-select v-model="addStudentId" filterable placeholder="选择学生加入名单" style="width:260px">
          <el-option v-for="s in addableStudents" :key="s.id" :label="`${s.realName}（${s.studentNo} · ${s.className}）`" :value="s.id" />
        </el-select>
        <el-button type="primary" :disabled="!addStudentId" @click="addStudent"><el-icon><Plus /></el-icon>&nbsp;加入名单</el-button>
        <span class="small muted" style="margin-left:auto;">当前 {{ roster.length }} 人</span>
      </div>
      <div class="table-scroll" style="max-height: 380px; overflow-y: auto;">
        <el-table :data="roster" stripe size="small">
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="realName" label="姓名" width="100" />
          <el-table-column prop="className" label="行政班" width="110" />
          <el-table-column prop="majorName" label="专业" min-width="150" />
          <el-table-column label="操作" width="90" align="center">
            <template #default="{ row }">
              <el-button link type="danger" @click="removeStudent(row)">移出</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listTeachClasses, createTeachClass, updateTeachClass, deleteTeachClass,
  listTeachClassStudents, addTeachClassStudent, removeTeachClassStudent, getAdminOptions,
} from '../../api'

const options = ref({ courses: [], teachers: [], assistants: [], classes: [], students: [] })
const list = ref([])
const loading = ref(false)
const keyword = ref('')
const visible = ref(false)
const saving = ref(false)
const formRef = ref(null)

const emptyForm = () => ({ id: null, code: '', name: '', courseId: null, semester: '2026-2027-1', teacherId: null, assistantId: null, status: 1, clazzIds: [] })
const form = reactive(emptyForm())

const rules = {
  code: [{ required: true, message: '请输入教学班编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入教学班名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  semester: [{ required: true, message: '请选择学期', trigger: 'change' }],
  teacherId: [{ required: true, message: '请选择任课教师', trigger: 'change' }],
}

const filtered = computed(() => {
  const k = keyword.value.toLowerCase()
  return list.value.filter((t) => !k || t.name.toLowerCase().includes(k) || t.code.toLowerCase().includes(k) || (t.teacherName || '').includes(k))
})

function className(id) {
  return options.value.classes.find((c) => c.id === id)?.name || `班级#${id}`
}

async function load() {
  loading.value = true
  try {
    list.value = await listTeachClasses()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, emptyForm())
  visible.value = true
}

function openEdit(tc) {
  Object.assign(form, {
    id: tc.id, code: tc.code, name: tc.name, courseId: tc.courseId, semester: tc.semester,
    teacherId: tc.teacherId, assistantId: tc.assistantId || null, status: tc.status,
    clazzIds: tc.clazzIds ? [...tc.clazzIds] : [],
  })
  visible.value = true
}

async function save() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const payload = {
      code: form.code, name: form.name, courseId: form.courseId, semester: form.semester,
      teacherId: form.teacherId, assistantId: form.assistantId, status: form.status, clazzIds: form.clazzIds,
    }
    if (form.id) await updateTeachClass(form.id, payload)
    else await createTeachClass(payload)
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function onCmd(cmd, tc) {
  if (cmd === 'edit') openEdit(tc)
  else if (cmd === 'roster') openRoster(tc)
  else if (cmd === 'delete') {
    ElMessageBox.confirm(`确定删除教学班「${tc.name}」吗？若已有作业将无法删除。`, '删除确认', { type: 'warning' })
      .then(async () => {
        await deleteTeachClass(tc.id)
        ElMessage.success('已删除')
        load()
      })
      .catch(() => {})
  }
}

// 名单
const rosterVisible = ref(false)
const rosterTc = ref(null)
const roster = ref([])
const addStudentId = ref(null)
const addableStudents = computed(() => {
  const ids = new Set(roster.value.map((s) => s.id))
  return (options.value.students || []).filter((s) => !ids.has(s.id))
})

async function openRoster(tc) {
  rosterTc.value = tc
  rosterVisible.value = true
  addStudentId.value = null
  roster.value = await listTeachClassStudents(tc.id)
}

async function addStudent() {
  await addTeachClassStudent(rosterTc.value.id, addStudentId.value)
  ElMessage.success('已加入名单')
  addStudentId.value = null
  roster.value = await listTeachClassStudents(rosterTc.value.id)
  load()
}

function removeStudent(row) {
  ElMessageBox.confirm(`确定将「${row.realName}」移出教学班吗？`, '移出名单', { type: 'warning' })
    .then(async () => {
      await removeTeachClassStudent(rosterTc.value.id, row.id)
      ElMessage.success('已移出')
      roster.value = await listTeachClassStudents(rosterTc.value.id)
      load()
    })
    .catch(() => {})
}

onMounted(async () => {
  const opt = await getAdminOptions()
  options.value = {
    courses: opt.courses || [], teachers: opt.teachers || [], assistants: opt.assistants || [],
    classes: opt.classes || [], students: opt.students || [],
  }
  load()
})
</script>

<style scoped>
.tc-card { display: flex; flex-direction: column; }
.tc-code { font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px; font-weight: 700; color: #4f46e5; background: #eef2ff; padding: 3px 9px; border-radius: 7px; }
.tc-name { margin: 12px 0 6px; font-size: 16.5px; color: var(--ch-ink); }
.tc-info { display: flex; flex-direction: column; gap: 7px; margin-top: 12px; padding: 12px 14px; border-radius: 12px; background: #f8f9fd; font-size: 13px; color: #475569; }
.tc-info div { display: flex; align-items: center; gap: 8px; }
.tc-info .el-icon { color: #6366f1; }
</style>