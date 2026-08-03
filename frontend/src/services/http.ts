import axios from 'axios'

// axios 实例：baseURL 使用相对路径，请求经 Vite dev proxy 转发到后端（见 design D4）。
export const http = axios.create({
  baseURL: '/',
  timeout: 5000,
})
