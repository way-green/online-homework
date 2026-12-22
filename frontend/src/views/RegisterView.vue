<template>
  <div class="auth-wrap">
    <section class="auth-left">
      <div class="auth-brand">
        <div class="logo-box">&lt;/&gt;</div>
        <div>
          <b>码上作业 CodeHive</b>
          <span>计算机学科在线作业系统</span>
        </div>
      </div>

      <div class="auth-hero">
        <h1>加入课堂，<br />开启你的<em>代码学习</em>之旅</h1>
        <p>注册后选择所在专业与班级，即可看到任课教师发布的作业、实时成绩反馈、错题解析与专属学情画像。注册完成后可使用用户名（学号）与密码登录。</p>
        <div class="auth-features">
          <div class="auth-feature"><el-icon><CircleCheckFilled /></el-icon><span>选择专业 → 班级，自动关联课程</span></div>
          <div class="auth-feature"><el-icon><Timer /></el-icon><span>作业倒计时与离线草稿保存</span></div>
          <div class="auth-feature"><el-icon><TrendCharts /></el-icon><span>成绩趋势与知识点掌握分析</span></div>
          <div class="auth-feature"><el-icon><Collection /></el-icon><span>答错自动进入错题本</span></div>
        </div>
      </div>

      <div class="auth-foot">江西理工大学信息工程学院 · 《Java Web 应用》课程设计</div>
    </section>

    <section class="auth-right">
      <div class="auth-panel" style="max-width:460px;">
        <h2>学生注册</h2>
        <div class="sub">填写以下信息创建你的学生账号</div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <div class="grid" style="grid-template-columns:repeat(2,minmax(0,1fr));gap:0 12px;">
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model.trim="form.realName" placeholder="请输入真实姓名" />
            </el-form-item>
            <el-form-item label="用户名（学号）" prop="username">
              <el-input v-model.trim="form.username" placeholder="如 2023010101" />
            </el-form-item>
            <el-form-item label="所在专业" prop="majorId">
              <el-select v-model="form.majorId" placeholder="请选择专业" style="width:100%" @change="form.classId = null">
                <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="所在班级" prop="classId">
              <el-select v-model="form.classId" placeholder="请先选择专业" style="width:100%" :disabled="!form.majorId">
                <el-option v-for="c in filteredClasses" :key="c.id" :label="`${c.name}（${c.grade}级）`" :value="c.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" type="password" show-password placeholder="至少 6 位" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="form.confirm" type="password" show-password placeholder="再次输入密码" />
            </el-form-item>
          </div>
          <el-form-item label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-button type="primary" size="large" class="w-100" :loading="loading" @click="submit" style="height:44px;font-size:15px;">
            注册并登录
          </el-button>
        </el-form>

        <div class="flex justify-between items-center mt-16" style="font-size:13px;">
          <span class="muted">已有账号？</span>
          <router-link to="/login" style="color:#4f46e5;font-weight:600;">返回登录 →</router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getRegisterOptions, register } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()
const formRef = ref(null)
const loading = ref(false)
const majors = ref([])
const classes = ref([])

const form = reactive({
  realName: '',
  username: '',
  majorId: null,
  classId: null,
  gender: 1,
  password: '',
  confirm: '',
})

const filteredClasses = computed(() => classes.value.filter((c) => c.majorId === form.majorId))

const rules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  username: [
    { required: true, message: '请输入用户名（学号）', trigger: 'blur' },
    { min: 4, max: 20, message: '用户名长度 4-20 位', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9]+$/, message: '用户名只能包含字母与数字', trigger: 'blur' },
  ],
  majorId: [{ required: true, message: '请选择专业', trigger: 'change' }],
  classId: [{ required: true, message: '请选择班级', trigger: 'change' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' },
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        if (value !== form.password) cb(new Error('两次输入的密码不一致'))
        else cb()
      },
      trigger: 'blur',
    },
  ],
}

onMounted(async () => {
  const data = await getRegisterOptions()
  majors.value = data.majors || []
  classes.value = data.classes || []
})

async function submit() {
  if (!(await formRef.value.validate().catch(() => false))) return
  loading.value = true
  try {
    await register({
      username: form.username,
      studentNo: form.username, // 学生注册以学号作为用户名
      password: form.password,
      realName: form.realName,
      gender: form.gender,
      majorId: form.majorId,
      classId: form.classId,
    })
    ElMessage.success('注册成功，正在为你登录…')
    await store.login({ username: form.username, password: form.password })
    router.replace('/student/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
@media (max-width: 900px) {
  .auth-panel :deep(.grid) { grid-template-columns: 1fr !important; }
}
</style>