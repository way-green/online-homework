<template>
  <div class="portal-loading">
    <div class="spinner"></div>
    <p>正在进入你的工作空间…</p>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()

onMounted(() => {
  if (!store.token) {
    router.replace('/login')
    return
  }
  router.replace(store.homePath)
})
</script>

<style scoped>
.portal-loading {
  height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  color: #64748b;
}
.spinner {
  width: 40px; height: 40px;
  border-radius: 50%;
  border: 3px solid #e0e7ff;
  border-top-color: #4f46e5;
  animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
</style>