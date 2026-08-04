import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia, type Pinia } from 'pinia'
import ProductDetailView from './ProductDetailView.vue'
import * as service from '@/services/catalog.service'
import type { ProductDetail } from '@/types/catalog'

// 组件用 useRoute() 读取 id，这里固定为 2。
vi.mock('vue-router', () => ({ useRoute: () => ({ params: { id: '2' } }) }))

const stubs = {
  'el-button': { template: '<button v-bind="$attrs"><slot/></button>' },
  'router-link': { template: '<a><slot/></a>' },
}

let pinia: Pinia
function mountView() {
  return mount(ProductDetailView, { global: { plugins: [pinia], stubs } })
}

const soldOutNoImage: ProductDetail = {
  id: 2, name: '小米手机', description: '高性价比', price: 1999, imageUrl: null,
  stock: 0, inStock: false, categoryId: 1, categoryName: '手机数码', createdAt: '2026-01-11T00:00:00Z',
}

describe('ProductDetailView', () => {
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    vi.restoreAllMocks()
  })

  it('shows placeholder, sold-out mark and disabled add-to-cart for a sold-out no-image product', async () => {
    vi.spyOn(service, 'fetchProduct').mockResolvedValue(soldOutNoImage)

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('[data-testid="image-placeholder"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="sold-out-tag"]').exists()).toBe(true)
    const addBtn = wrapper.find('[data-testid="add-cart-btn"]')
    expect(addBtn.attributes('disabled')).not.toBeUndefined()
  })

  it('shows a not-found state on 404 without a generic error', async () => {
    vi.spyOn(service, 'fetchProduct').mockRejectedValue({ isAxiosError: true, response: { status: 404 } })

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('[data-testid="state-notfound"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="state-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="product-detail"]').exists()).toBe(false)
  })

  it('shows the loading indicator while the detail request is pending', async () => {
    vi.spyOn(service, 'fetchProduct').mockReturnValue(new Promise(() => {}))

    const wrapper = mountView()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="state-loading"]').exists()).toBe(true)
  })
})
