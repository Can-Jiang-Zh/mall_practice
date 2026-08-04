import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia, type Pinia } from 'pinia'
import { createRouter, createMemoryHistory, type Router } from 'vue-router'
import ProductDetailView from './ProductDetailView.vue'
import * as service from '@/services/catalog.service'
import type { ProductDetail } from '@/types/catalog'

const stubs = {
  'el-button': { template: '<button v-bind="$attrs"><slot/></button>' },
}

const routes = [
  { path: '/products', name: 'catalog', component: { template: '<div/>' } },
  { path: '/products/:id', name: 'product-detail', component: ProductDetailView },
]

function productAt(id: number, imageUrl: string | null = null): ProductDetail {
  return {
    id, name: `商品${id}`, description: '描述', price: 1999, imageUrl,
    stock: 5, inStock: true, categoryId: 1, categoryName: '手机数码', createdAt: '2026-01-11T00:00:00Z',
  }
}

let pinia: Pinia
let router: Router

async function mountAt(id: string) {
  router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(`/products/${id}`)
  await router.isReady()
  const wrapper = mount(ProductDetailView, { global: { plugins: [pinia, router], stubs } })
  await flushPromises()
  return wrapper
}

describe('ProductDetailView', () => {
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    vi.restoreAllMocks()
  })

  it('shows placeholder, sold-out mark and disabled add-to-cart for a sold-out no-image product', async () => {
    vi.spyOn(service, 'fetchProduct').mockResolvedValue({
      ...productAt(2), stock: 0, inStock: false, imageUrl: null,
    })

    const wrapper = await mountAt('2')

    expect(wrapper.find('[data-testid="image-placeholder"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="sold-out-tag"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="add-cart-btn"]').attributes('disabled')).not.toBeUndefined()
  })

  it('shows a not-found state on 404 without a generic error', async () => {
    vi.spyOn(service, 'fetchProduct').mockRejectedValue({ isAxiosError: true, response: { status: 404 } })

    const wrapper = await mountAt('2')

    expect(wrapper.find('[data-testid="state-notfound"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="state-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="product-detail"]').exists()).toBe(false)
  })

  it('shows the loading indicator while the detail request is pending', async () => {
    vi.spyOn(service, 'fetchProduct').mockReturnValue(new Promise(() => {}))

    router = createRouter({ history: createMemoryHistory(), routes })
    await router.push('/products/2')
    await router.isReady()
    const wrapper = mount(ProductDetailView, { global: { plugins: [pinia, router], stubs } })
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="state-loading"]').exists()).toBe(true)
  })

  // 4.1 商品间导航（组件复用）刷新为新商品
  it('reloads and shows the new product when the route id changes', async () => {
    const spy = vi.spyOn(service, 'fetchProduct').mockImplementation((id: number) =>
      Promise.resolve(productAt(id)),
    )

    const wrapper = await mountAt('1')
    expect(wrapper.find('.name').text()).toBe('商品1')

    await router.push('/products/2')
    await flushPromises()

    expect(wrapper.find('.name').text()).toBe('商品2') // 未沿用商品1
    expect(spy).toHaveBeenLastCalledWith(2)
  })

  // 4.2 非法路由参数直接判不存在且不发请求
  it('shows not-found for a non-numeric id without calling the backend', async () => {
    const spy = vi.spyOn(service, 'fetchProduct')

    const wrapper = await mountAt('abc')

    expect(wrapper.find('[data-testid="state-notfound"]').exists()).toBe(true)
    expect(spy).not.toHaveBeenCalled()
  })

  it('shows not-found for a non-positive id without calling the backend', async () => {
    const spy = vi.spyOn(service, 'fetchProduct')

    const wrapper = await mountAt('-1')

    expect(wrapper.find('[data-testid="state-notfound"]').exists()).toBe(true)
    expect(spy).not.toHaveBeenCalled()
  })

  // 4.3 图片地址非空但加载失败时回退占位
  it('falls back to the placeholder when the image fails to load', async () => {
    vi.spyOn(service, 'fetchProduct').mockResolvedValue(productAt(1, 'http://broken/x.png'))

    const wrapper = await mountAt('1')
    expect(wrapper.find('img').exists()).toBe(true)
    expect(wrapper.find('[data-testid="image-placeholder"]').exists()).toBe(false)

    await wrapper.find('img').trigger('error')

    expect(wrapper.find('img').exists()).toBe(false)
    expect(wrapper.find('[data-testid="image-placeholder"]').exists()).toBe(true)
  })
})
