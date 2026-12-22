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
        <div class="hero-chip" style="display:inline-flex;margin-bottom:18px;padding:5px 13px;border-radius:999px;background:rgba(255,255,255,.12);border:1px solid rgba(255,255,255,.2);font-size:12px;">
          Spring Boot 4 · Vue 3 · MySQL 8
        </div>
        <h1>让每一次作业<br />都有<em>回响</em>与<em>成长</em></h1>
        <p>面向高校计算机类课程的全流程在线作业平台：题库组卷、在线作答、客观题自动判分、主观题复核申诉、错题归集与多维学情画像。</p>
        <div class="auth-features">
          <div class="auth-feature"><el-icon><CircleCheckFilled /></el-icon><span>客观题自动判分 + 迟交扣分</span></div>
          <div class="auth-feature"><el-icon><DataAnalysis /></el-icon><span>知识点掌握度雷达画像</span></div>
          <div class="auth-feature"><el-icon><Notebook /></el-icon><span>错题本自动归集与复习</span></div>
          <div class="auth-feature"><el-icon><ChatLineSquare /></el-icon><span>成绩复核申诉与留痕审计</span></div>
        </div>
      </div>

      <div class="auth-foot">江西理工大学信息工程学院 · 《Java Web 应用》课程设计</div>
    </section>

    <section class="auth-right">
      <div class="auth-panel">
        <h2>欢迎回来 👋</h2>
        <div class="sub">登录你的账号，继续今天的学习与教学</div>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model.trim="form.username" placeholder="用户名 / 学号 / 工号" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码" show-password>
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-button type="primary" size="large" class="w-100" :loading="loading" @click="submit" style="height:44px;font-size:15px;">
            登 录
          </el-button>
        </el-form>

        <div class="flex justify-between items-center mt-16" style="font-size:13px;">
          <span class="muted">还没有学生账号？</span>
          <router-link to="/register" style="color:#4f46e5;font-weight:600;">学生自主注册 →</router-link>
        </div>

        <div class="demo-accounts">
          <div class="t"><el-icon><MagicStick /></el-icon>演示账号（点击自动填充，密码均为 123456）</div>
          <div class="row">
            <span class="demo-chip" @click="fill('admin')">管理员 admin</span>
            <span class="demo-chip" @click="fill('t_zhang')">教师 t_zhang</span>
            <span class="demo-chip" @click="fill('a_liu')">助教 a_liu</span>
            <span class="demo-chip" @click="fill('2023010101')">学生 2023010101</span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

function fill(username) {
  form.username = username
  form.password = '123456'
}

async function submit() {
  if (!(await formRef.value.validate().catch(() => false))) return
  loading.value = true
  try {
    const data = await store.login({ username: form.username, password: form.password })
    ElMessage.success(`欢迎回来，${data.user.realName}！`)
    router.replace(store.homePath)
  } finally {
    loading.value = false
  }
}
</script>