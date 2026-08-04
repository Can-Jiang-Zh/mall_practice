import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import axios from 'axios'
import { fetchCategories, fetchProduct, fetchProducts } from '@/services/catalog.service'
import type { Category, ProductDetail, ProductSummary, SortOption } from '@/types/catalog'

const DEFAULT_SIZE = 12

// 承载商品目录的列表三态（loading/error/data）+ 详情三态。
export const useCatalogStore = defineStore('catalog', () => {
  // ---- 列表状态 ----
  const items = ref<ProductSummary[]>([])
  const page = ref(1) // 1-based
  const size = ref(DEFAULT_SIZE)
  const total = ref(0)
  const totalPages = ref(0)
  const loading = ref(false)
  const error = ref<string | null>(null)

  // ---- 筛选条件 ----
  const keyword = ref('')
  const categoryId = ref<number | null>(null)
  const sort = ref<SortOption>('default')
  const categories = ref<Category[]>([])

  // ---- 详情状态 ----
  const detail = ref<ProductDetail | null>(null)
  const detailLoading = ref(false)
  const detailError = ref<string | null>(null)
  const detailNotFound = ref(false)
  // 详情请求序号：并发切换时只采纳最后一次请求，过期响应丢弃。
  let detailRequestSeq = 0

  const hasActiveFilters = computed(
    () => keyword.value.trim() !== '' || categoryId.value != null,
  )
  // 区分两种空态：目录本身为空 vs 筛选无结果。
  const isEmptyCatalog = computed(
    () => !loading.value && !error.value && items.value.length === 0 && !hasActiveFilters.value,
  )
  const isEmptyFiltered = computed(
    () => !loading.value && !error.value && items.value.length === 0 && hasActiveFilters.value,
  )

  async function loadProducts(): Promise<void> {
    loading.value = true
    error.value = null
    items.value = []
    try {
      const res = await fetchProducts({
        keyword: keyword.value,
        categoryId: categoryId.value,
        sort: sort.value,
        page: page.value,
        size: size.value,
      })
      items.value = res.items
      page.value = res.page
      size.value = res.size
      total.value = res.total
      totalPages.value = res.totalPages
    } catch (e) {
      error.value = e instanceof Error ? e.message : '加载商品失败'
    } finally {
      loading.value = false
    }
  }

  async function loadCategories(): Promise<void> {
    try {
      categories.value = await fetchCategories()
    } catch {
      // 分类加载失败不阻断列表；下拉退化为空即可
      categories.value = []
    }
  }

  function setPage(next: number): void {
    page.value = next
    void loadProducts()
  }

  function applyFilters(next: { keyword?: string; categoryId?: number | null; sort?: SortOption }): void {
    if (next.keyword !== undefined) keyword.value = next.keyword
    if (next.categoryId !== undefined) categoryId.value = next.categoryId
    if (next.sort !== undefined) sort.value = next.sort
    page.value = 1 // 改变筛选回到第一页
    void loadProducts()
  }

  function clearFilters(): void {
    keyword.value = ''
    categoryId.value = null
    sort.value = 'default'
    page.value = 1
    void loadProducts()
  }

  async function loadDetail(id: number): Promise<void> {
    const requestId = ++detailRequestSeq
    detailLoading.value = true
    detailError.value = null
    detailNotFound.value = false
    detail.value = null
    try {
      const result = await fetchProduct(id)
      if (requestId !== detailRequestSeq) return // 已被更新的请求取代，丢弃过期响应
      detail.value = result
    } catch (e) {
      if (requestId !== detailRequestSeq) return
      if (axios.isAxiosError(e) && e.response?.status === 404) {
        detailNotFound.value = true
      } else {
        detailError.value = e instanceof Error ? e.message : '加载商品详情失败'
      }
    } finally {
      if (requestId === detailRequestSeq) detailLoading.value = false
    }
  }

  // 非法路由参数等场景：直接置「不存在」态，并使任何在途详情请求过期。
  function showDetailNotFound(): void {
    detailRequestSeq++
    detail.value = null
    detailError.value = null
    detailNotFound.value = true
    detailLoading.value = false
  }

  return {
    items, page, size, total, totalPages, loading, error,
    keyword, categoryId, sort, categories,
    detail, detailLoading, detailError, detailNotFound,
    hasActiveFilters, isEmptyCatalog, isEmptyFiltered,
    loadProducts, loadCategories, setPage, applyFilters, clearFilters,
    loadDetail, showDetailNotFound,
  }
})
