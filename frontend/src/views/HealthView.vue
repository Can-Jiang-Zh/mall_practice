<script setup lang="ts">
import { onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useHealthStore } from '@/stores/health'

const store = useHealthStore()
const { status, loading, error } = storeToRefs(store)

onMounted(() => {
  void store.load()
})
</script>

<template>
  <main class="health">
    <h1>Mall Practice</h1>
    <p class="hint">后端健康检查（经 Vite proxy 访问 /actuator/health）</p>

    <p v-if="loading" class="state loading" role="status">正在检查后端健康状态…</p>
    <p v-else-if="error" class="state error" role="alert">无法连接后端：{{ error }}</p>
    <p v-else-if="status" class="state ok">后端健康状态：{{ status }}</p>

    <button :disabled="loading" @click="store.load()">重新检查</button>
  </main>
</template>

<style scoped>
.health {
  max-width: 480px;
  margin: 4rem auto;
  font-family: system-ui, sans-serif;
  text-align: center;
}
.state {
  font-size: 1.1rem;
  padding: 0.75rem;
  border-radius: 6px;
}
.state.loading {
  color: #666;
}
.state.ok {
  color: #237804;
  background: #f6ffed;
}
.state.error {
  color: #a8071a;
  background: #fff1f0;
}
</style>
