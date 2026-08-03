import { http } from './http'
import type { HealthResponse } from '@/types/health'

// 封装后端健康检查调用；组件/store 只通过该 service 访问 API。
export async function fetchHealth(): Promise<HealthResponse> {
  const { data } = await http.get<HealthResponse>('/actuator/health')
  return data
}
