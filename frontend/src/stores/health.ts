import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchHealth } from '@/services/health.service'
import type { HealthStatus } from '@/types/health'

// 承载健康检查的三态：loading / 成功(status) / 错误(error)。
export const useHealthStore = defineStore('health', () => {
  const status = ref<HealthStatus | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function load(): Promise<void> {
    loading.value = true
    error.value = null
    status.value = null
    try {
      const res = await fetchHealth()
      status.value = res.status
    } catch (e) {
      error.value = e instanceof Error ? e.message : '请求失败'
    } finally {
      loading.value = false
    }
  }

  return { status, loading, error, load }
})
