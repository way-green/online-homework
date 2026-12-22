<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>专业管理</h2>
        <p>维护学院下设专业，专业是班级、学生与培养方向的基础归属</p>
      </div>
      <div class="actions">
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>&nbsp;新增专业</el-button>
      </div>
    </div>

    <div class="grid grid-3">
      <div v-for="m in majors" :key="m.id" class="app-card major-card">
        <div class="flex justify-between items-start">
          <div class="major-icon"><el-icon><School /></el-icon></div>
          <div class="flex gap-8">
            <el-button circle size="small" @click="openEdit(m)"><el-icon><Edit /></el-icon></el-button>
            <el-button circle size="small" type="danger" plain @click="remove(m)"><el-icon><Delete /></el-icon></el-button>
          </div>
        </div>
        <h3>{{ m.name }}</h3>
        <div class="muted small">{{ m.college }} · 专业代码 {{ m.code }}</div>
        <div class="major-meta">
          <div><b>{{ m.classCount ?? 0 }}</b><span>班级数</span></div>
          <div><b>{{ m.studentCount ?? 0 }}</b><span>学生数</span></div>
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑专业' : '新增专业'" width="440px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="84px">
        <el-form-item label="专业代码" prop="code"><el-input v-model.trim="form.code" placeholder="如 080901" /></el-form-item>
        <el-form-item label="专业名称" prop="name"><el-input v-model.trim="form.name" placeholder="请输入专业名称" /></el-form-item>
        <el-form-item label="所属学院" prop="college"><el-input v-model.trim="form.college" placeholder="如 信息工程学院" /></el-form-item>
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
import { listMajors, createMajor, updateMajor, deleteMajor } from '../../api'

const majors = ref([])
const visible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, code: '', name: '', college: '信息工程学院' })
const rules = {
  code: [{ required: true, message: '请输入专业代码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入专业名称', trigger: 'blur' }],
  college: [{ required: true, message: '请输入所属学院', trigger: 'blur' }],
}

async function load() {
  majors.value = await listMajors()
}

function openCreate() {
  Object.assign(form, { id: null, code: '', name: '', college: '信息工程学院' })
  visible.value = true
}

function openEdit(m) {
  Object.assign(form, { id: m.id, code: m.code, name: m.name, college: m.college })
  visible.value = true
}

async function save() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    if (form.id) await updateMajor(form.id, { code: form.code, name: form.name, college: form.college })
    else await createMajor({ code: form.code, name: form.name, college: form.college })
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function remove(m) {
  ElMessageBox.confirm(`确定删除专业「${m.name}」吗？若其下仍有班级将无法删除。`, '删除确认', { type: 'warning' })
    .then(async () => {
      await deleteMajor(m.id)
      ElMessage.success('已删除')
      load()
    })
    .catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.major-card { display: flex; flex-direction: column; }
.major-icon {
  width: 46px; height: 46px; border-radius: 14px;
  background: linear-gradient(135deg, #eef2ff, #e0e7ff);
  color: #4f46e5; font-size: 22px;
  display: flex; align-items: center; justify-content: center;
}
.major-card h3 { margin: 14px 0 4px; font-size: 17px; color: var(--ch-ink); }
.major-meta {
  display: flex; gap: 22px; margin-top: 14px; padding-top: 12px; border-top: 1px dashed var(--ch-border);
}
.major-meta b { display: block; font-size: 19px; color: #4338ca; }
.major-meta span { font-size: 12px; color: var(--ch-text-3); }
</style>