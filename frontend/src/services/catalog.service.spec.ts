import { describe, it, expect, vi, beforeEach } from 'vitest'
import { http } from './http'
import { fetchProducts, fetchProduct, fetchCategories } from './catalog.service'

describe('catalog.service', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('maps query params and trims keyword; omits empty ones', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({
      data: { items: [], page: 1, size: 12, total: 0, totalPages: 0 },
    })

    await fetchProducts({ keyword: '  手机  ', categoryId: 2, sort: 'priceAsc', page: 3, size: 10 })

    expect(get).toHaveBeenCalledWith('/api/products', {
      params: { keyword: '手机', categoryId: 2, sort: 'priceAsc', page: 3, size: 10 },
    })
  })

  it('drops blank keyword and null categoryId from params', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({
      data: { items: [], page: 1, size: 12, total: 0, totalPages: 0 },
    })

    await fetchProducts({ keyword: '   ', categoryId: null, page: 1 })

    expect(get).toHaveBeenCalledWith('/api/products', { params: { page: 1 } })
  })

  it('fetches a single product by id', async () => {
    vi.spyOn(http, 'get').mockResolvedValue({ data: { id: 7, name: 'x' } })

    const result = await fetchProduct(7)

    expect(result.id).toBe(7)
  })

  it('propagates errors from the HTTP layer', async () => {
    vi.spyOn(http, 'get').mockRejectedValue(new Error('boom'))

    await expect(fetchCategories()).rejects.toThrow('boom')
  })
})
