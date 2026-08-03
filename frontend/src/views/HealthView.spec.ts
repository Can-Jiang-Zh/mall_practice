import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import HealthView from './HealthView.vue'
import * as healthService from '@/services/health.service'

describe('HealthView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('renders the UP state when the backend is healthy', async () => {
    vi.spyOn(healthService, 'fetchHealth').mockResolvedValue({ status: 'UP' })

    const wrapper = mount(HealthView)
    await flushPromises()

    expect(wrapper.text()).toContain('UP')
    expect(wrapper.find('.state.ok').exists()).toBe(true)
  })

  it('renders the error state when the backend is unreachable', async () => {
    vi.spyOn(healthService, 'fetchHealth').mockRejectedValue(new Error('boom'))

    const wrapper = mount(HealthView)
    await flushPromises()

    expect(wrapper.text()).toContain('无法连接后端')
    expect(wrapper.find('.state.error').exists()).toBe(true)
  })
})
