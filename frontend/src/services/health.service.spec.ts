import { describe, it, expect, vi, beforeEach } from 'vitest'
import { http } from './http'
import { fetchHealth } from './health.service'

describe('health.service', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('returns the parsed health status on success', async () => {
    vi.spyOn(http, 'get').mockResolvedValue({ data: { status: 'UP' } })

    const result = await fetchHealth()

    expect(result.status).toBe('UP')
  })

  it('propagates errors from the HTTP layer', async () => {
    vi.spyOn(http, 'get').mockRejectedValue(new Error('network down'))

    await expect(fetchHealth()).rejects.toThrow('network down')
  })
})
