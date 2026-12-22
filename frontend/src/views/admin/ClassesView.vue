<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>班级管理</h2>
        <p>按专业维护行政班级；教学班配置时按行政班整班加入学生名单</p>
      </div>
      <div class="actions">
        <el-select v-model="filterMajor" placeholder="全部专业" clearable style="width: 180px">
          <el-option v-for="m in options.majors" :key="m.id" :label="m.name" :value="m.id" />
        </el-select>
        <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>&nbsp;新增班级</el-button>
      </div>
    </div>

    <div class="app-card">
      <div class="table-scroll">
        <el-table :data="filtered" stripe>
          <el-table-column prop="name" label="班级名称" min-width="130">
            <template #default="{ row }"><b>{{ row.name }}</b></template>
          </el-table-column>
          <el-table-column prop="code" label="班级编码" width="120" />
          <el-table-column prop="majorName" label="所属专业" min-width="160" />
          <el-table-column prop="grade" label="年级" width="90" align="center">
            <template #default="{ row }">{{ row.grade }} 级</template>
          </el-table-column>
          <el-table-column prop="studentCount" label="学生人数" width="100" align="center">
            <template #default="{ row }"><el-tag effect="plain">{{ row.studentCount ?? 0 }} 人</el-tag></template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑班级' : '新增班级'" width="440px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="84px">
        <el-form-item label="班级名称" prop="name"><el-input v-model.trim="form.name" placeholder="如 计科2303" /></el-form-item>
        <el-form-item label="班级编码" prop="code"><el-input v-model.trim="form.code" placeholder="如 CS2303" /></el-form-item>
        <el-form-item label="所属专业" prop="majorId">
          <el-select v-model="form.majorId" placeholder="请选择专业" style="width:100%">
            <el-option v-for="m in options.majors" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="入学年级" prop="grade">
          <el-input-number v-model="form.grade" :min="2015" :max="2035" style="width:100%" />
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
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listClasses, createClass, updateClass, deleteClass, getAdminOptions } from '../../api'

const classes = ref([])
const options = ref({ majors: [] })
const filterMajor = ref(null)
const visible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, name: '', code: '', majorId: null, grade: 2026 })
const rules = {
  name: [{ required: true, message: '请输入班级名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入班级编码', trigger: 'blur' }],
  majorId: [{ required: true, message: '请选择专业', trigger: 'change' }],
  grade: [{ required: true, message: '请输入年级', trigger: 'change' }],
}

const filtered = computed(() => classes.value.filter((c) => !filterMajor.value || c.majorId === filterMajor.value))

async function load() {
  const [cs, opt] = await Promise.all([listClasses(), getAdminOptions()])
  classes.value = cs
  options.value = { majors: opt.majors || [] }
}

function openCreate() {
  Object.assign(form, { id: null, name: '', code: '', majorId: filterMajor.value || null, grade: 2026 })
  visible.value = true
}

function openEdit(row) {
  Object.assign(form, { id: row.id, name: row.name, code: row.code, majorId: row.majorId, grade: row.grade })
  visible.value = true
}

async function save() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const payload = { name: form.name, code: form.code, majorId: form.majorId, grade: form.grade }
    if (form.id) await updateClass(form.id, payload)
    else await createClass(payload)
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

function remove(row) {
  ElMessageBox.confirm(`确定删除班级「${row.name}」吗？若班级下仍有学生将无法删除。`, '删除确认', { type: 'warning' })
    .then(async () => {
      await deleteClass(row.id)
      ElMessage.success('已删除')
      load()
    })
    .catch(() => {})
}

onMounted(load)
</script>