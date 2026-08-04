import { describe, it, expect, vi, beforeEach } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useCatalogStore } from './catalog'
import * as service from '@/services/catalog.service'
import type { Page, ProductDetail, ProductSummary } from '@/types/catalog'

function detailOf(id: number): ProductDetail {
  return {
    id, name: `商品${id}`, description: '描述', price: 1999, imageUrl: null,
    stock: 5, inStock: true, categoryId: 1, categoryName: '手机数码', createdAt: '2026-01-11T00:00:00Z',
  }
}

function pageOf(items: ProductSummary[], total = items.length): Page<ProductSummary> {
  return { items, page: 1, size: 12, total, totalPages: total === 0 ? 0 : 1 }
}

const sample: ProductSummary = {
  id: 1, name: 'iPhone 15', price: 6999, imageUrl: 'x', inStock: true, categoryId: 1, categoryName: '手机数码',
}

describe('catalog store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads products into data state and clears loading/error', async () => {
    vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([sample], 1))
    const store = useCatalogStore()

    await store.loadProducts()

    expect(store.items).toHaveLength(1)
    expect(store.total).toBe(1)
    expect(store.loading).toBe(false)
    expect(store.error).toBeNull()
  })

  it('captures error state on failure', async () => {
    vi.spyOn(service, 'fetchProducts').mockRejectedValue(new Error('network down'))
    const store = useCatalogStore()

    await store.loadProducts()

    expect(store.error).toBe('network down')
    expect(store.items).toHaveLength(0)
  })

  it('flags empty catalog when no products and no active filters', async () => {
    vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([], 0))
    const store = useCatalogStore()

    await store.loadProducts()

    expect(store.isEmptyCatalog).toBe(true)
    expect(store.isEmptyFiltered).toBe(false)
  })

  it('flags filtered-empty when no products but a filter is active', async () => {
    vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([], 0))
    const store = useCatalogStore()

    await store.applyFilters({ keyword: 'zzz' })

    expect(store.hasActiveFilters).toBe(true)
    expect(store.isEmptyFiltered).toBe(true)
    expect(store.isEmptyCatalog).toBe(false)
  })

  it('clearFilters resets keyword/category/sort and reloads', async () => {
    const spy = vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([sample], 1))
    const store = useCatalogStore()
    await store.applyFilters({ keyword: 'x', categoryId: 2, sort: 'priceAsc' })

    store.clearFilters()

    expect(store.keyword).toBe('')
    expect(store.categoryId).toBeNull()
    expect(store.sort).toBe('default')
    expect(spy).toHaveBeenCalled()
  })

  it('sets detailNotFound on 404 without a generic error', async () => {
    vi.spyOn(service, 'fetchProduct').mockRejectedValue({ isAxiosError: true, response: { status: 404 } })
    const store = useCatalogStore()

    await store.loadDetail(999)

    expect(store.detailNotFound).toBe(true)
    expect(store.detailError).toBeNull()
    expect(store.detail).toBeNull()
  })

  it('keeps the last requested product when responses arrive out of order', async () => {
    let resolveA!: (v: ProductDetail) => void
    const pendingA = new Promise<ProductDetail>((r) => { resolveA = r })
    vi.spyOn(service, 'fetchProduct').mockImplementation((id: number) =>
      id === 1 ? pendingA : Promise.resolve(detailOf(id)),
    )
    const store = useCatalogStore()

    const loadA = store.loadDetail(1) // 先发，慢
    const loadB = store.loadDetail(2) // 后发，先返回
    resolveA(detailOf(1)) // A 的慢响应最后到达
    await Promise.all([loadA, loadB])

    // 以最后请求（B）为准，不被后到的 A 覆盖
    expect(store.detail?.id).toBe(2)
  })
})
