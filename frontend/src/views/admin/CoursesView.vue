<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>课程管理</h2>
        <p>课程是题库与教学班的载体，每门课程下可维护知识点体系与题目</p>
      </div>
      <div class="actions">
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>&nbsp;新增课程</el-button>
      </div>
    </div>

    <div class="grid grid-3">
      <div v-for="c in courses" :key="c.id" class="app-card course-card">
        <div class="flex justify-between items-start">
          <div>
            <div class="flex items-center gap-8">
              <span class="course-code">{{ c.code }}</span>
              <el-tag effect="plain" size="small">{{ c.category || '专业课程' }}</el-tag>
            </div>
            <h3>{{ c.name }}</h3>
          </div>
          <el-dropdown trigger="click" @command="(cmd) => onCmd(cmd, c)">
            <el-button circle size="small"><el-icon><MoreFilled /></el-icon></el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit"><el-icon><Edit /></el-icon>编辑课程</el-dropdown-item>
                <el-dropdown-item command="delete" divided><el-icon><Delete /></el-icon>删除课程</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        <p class="desc">{{ c.description || '暂无课程简介' }}</p>
        <div class="course-meta">
          <span><el-icon><Star /></el-icon>{{ c.credit }} 学分</span>
          <span><el-icon><Notebook /></el-icon>{{ c.questionCount ?? 0 }} 道题</span>
          <span><el-icon><Management /></el-icon>{{ c.teachClassCount ?? 0 }} 个教学班</span>
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑课程' : '新增课程'" width="500px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="84px">
        <el-form-item label="课程代码" prop="code"><el-input v-model.trim="form.code" placeholder="如 CS304" /></el-form-item>
        <el-form-item label="课程名称" prop="name"><el-input v-model.trim="form.name" placeholder="请输入课程名称" /></el-form-item>
        <el-form-item label="学分" prop="credit"><el-input-number v-model="form.credit" :min="0.5" :max="10" :step="0.5" style="width:100%" /></el-form-item>
        <el-form-item label="课程类别" prop="category">
          <el-select v-model="form.category" style="width:100%">
            <el-option label="专业必修" value="专业必修" />
            <el-option label="专业选修" value="专业选修" />
            <el-option label="公共基础" value="公共基础" />
            <el-option label="通识教育" value="通识教育" />
          </el-select>
        </el-form-item>
        <el-form-item label="课程简介" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="简要介绍课程内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listAdminCourses, createCourse, updateCourse, deleteCourse } from '../../api'

const courses = ref([])
const visible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, code: '', name: '', credit: 3, category: '专业必修', description: '' })
const rules = {
  code: [{ required: true, message: '请输入课程代码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
}

async function load() {
  courses.value = await listAdminCourses()
}

function openCreate() {
  Object.assign(form, { id: null, code: '', name: '', credit: 3, category: '专业必修', description: '' })
  visible.value = true
}

function openEdit(c) {
  Object.assign(form, { id: c.id, code: c.code, name: c.name, credit: c.credit, category: c.category, description: c.description })
  visible.value = true
}

async function save() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const payload = { code: form.code, name: form.name, credit: form.credit, category: form.category, description: form.description }
    if (form.id) await updateCourse(form.id, payload)
    else await createCourse(payload)
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function onCmd(cmd, c) {
  if (cmd === 'edit') openEdit(c)
  else if (cmd === 'delete') {
    ElMessageBox.confirm(`确定删除课程「${c.name}」吗？`, '删除确认', { type: 'warning' })
      .then(async () => {
        await deleteCourse(c.id)
        ElMessage.success('已删除')
        load()
      })
      .catch(() => {})
  }
}

onMounted(load)
</script>

<style scoped>
.course-card { display: flex; flex-direction: column; }
.course-code {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 12px; font-weight: 700; color: #4f46e5;
  background: #eef2ff; padding: 3px 9px; border-radius: 7px;
}
.course-card h3 { margin: 12px 0 0; font-size: 17px; color: var(--ch-ink); }
.course-card .desc {
  margin: 10px 0 0; color: var(--ch-text-2); font-size: 13px; line-height: 1.7;
  min-height: 44px; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.course-meta {
  display: flex; gap: 14px; flex-wrap: wrap; margin-top: 14px; padding-top: 12px;
  border-top: 1px dashed var(--ch-border); font-size: 12.5px; color: var(--ch-text-2);
}
.course-meta span { display: inline-flex; align-items: center; gap: 4px; }
.course-meta .el-icon { color: #6366f1; }
</style>