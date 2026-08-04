import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia, type Pinia } from 'pinia'
import CatalogView from './CatalogView.vue'
import { useCatalogStore } from '@/stores/catalog'
import * as service from '@/services/catalog.service'
import type { Page, ProductSummary } from '@/types/catalog'

// 轻量 stub：el-button 转发点击，其余 Element Plus 组件渲染插槽即可。
const stubs = {
  'el-button': { template: '<button v-bind="$attrs"><slot/></button>' },
  'el-input': { template: '<input />' },
  'el-select': { template: '<div><slot/></div>' },
  'el-option': { template: '<div><slot/></div>' },
  'el-pagination': { template: '<div class="pager-stub"></div>' },
  'router-link': { template: '<a><slot/></a>' },
}

function pageOf(items: ProductSummary[], total = items.length): Page<ProductSummary> {
  return { items, page: 1, size: 12, total, totalPages: total === 0 ? 0 : 1 }
}

let pinia: Pinia

function mountView() {
  return mount(CatalogView, { global: { plugins: [pinia], stubs } })
}

describe('CatalogView', () => {
  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    vi.restoreAllMocks()
    vi.spyOn(service, 'fetchCategories').mockResolvedValue([])
  })

  it('shows empty-catalog state when there are no products and no filters', async () => {
    vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([], 0))

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('[data-testid="state-empty-catalog"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('暂无商品')
  })

  it('shows filtered-empty state with a clear-filters action', async () => {
    vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([], 0))

    const wrapper = mountView()
    await flushPromises()

    // 施加筛选后仍为空 → 展示“没有找到匹配的商品”与清除筛选（组件与测试共享同一 pinia）
    const store = useCatalogStore()
    await store.applyFilters({ keyword: 'zzz' })
    await flushPromises()

    expect(wrapper.find('[data-testid="state-empty-filtered"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="clear-filters-btn"]').exists()).toBe(true)
  })

  it('shows error state and retries on button click', async () => {
    const fetch = vi.spyOn(service, 'fetchProducts').mockRejectedValue(new Error('boom'))

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('[data-testid="state-error"]').exists()).toBe(true)

    fetch.mockResolvedValueOnce(pageOf([]))
    await wrapper.find('[data-testid="retry-btn"]').trigger('click')
    await flushPromises()

    expect(fetch).toHaveBeenCalledTimes(2)
  })

  it('shows the loading indicator while the request is pending', async () => {
    // 永不 resolve 的请求 → 保持加载中；不 flush，直接断言加载态
    vi.spyOn(service, 'fetchProducts').mockReturnValue(new Promise(() => {}))

    const wrapper = mountView()
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="state-loading"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="state-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="state-empty-catalog"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="product-grid"]').exists()).toBe(false)
  })

  it('renders prices with two decimals', async () => {
    const p: ProductSummary = {
      id: 6, name: 'OpenSpec 实战', price: 89, imageUrl: null, inStock: true, categoryId: 3, categoryName: '图书',
    }
    vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([p], 1))

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.find('.price').text()).toBe('￥89.00')
  })

  it('renders a grid with sold-out tag and image placeholder', async () => {
    const inStock: ProductSummary = {
      id: 1, name: 'iPhone 15', price: 6999, imageUrl: 'http://img/x', inStock: true, categoryId: 1, categoryName: '手机数码',
    }
    const soldOutNoImage: ProductSummary = {
      id: 2, name: '机械键盘', price: 399, imageUrl: null, inStock: false, categoryId: 1, categoryName: '手机数码',
    }
    vi.spyOn(service, 'fetchProducts').mockResolvedValue(pageOf([inStock, soldOutNoImage], 2))

    const wrapper = mountView()
    await flushPromises()

    expect(wrapper.findAll('[data-testid="product-card"]')).toHaveLength(2)
    expect(wrapper.find('[data-testid="sold-out-tag"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="image-placeholder"]').exists()).toBe(true)
    // 售罄商品的加购按钮禁用
    const disabledBtn = wrapper
      .findAll('[data-testid="add-cart-btn"]')
      .find((b) => b.attributes('disabled') !== undefined)
    expect(disabledBtn).toBeTruthy()
  })
})
