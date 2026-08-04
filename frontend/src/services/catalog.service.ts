import { http } from './http'
import type { Category, Page, ProductDetail, ProductQuery, ProductSummary } from '@/types/catalog'

// 封装商品目录相关的后端调用；组件/store 只通过该 service 访问 API。

export async function fetchProducts(query: ProductQuery = {}): Promise<Page<ProductSummary>> {
  const params: Record<string, unknown> = {}
  if (query.keyword && query.keyword.trim() !== '') params.keyword = query.keyword.trim()
  if (query.categoryId != null) params.categoryId = query.categoryId
  if (query.sort) params.sort = query.sort
  if (query.page != null) params.page = query.page
  if (query.size != null) params.size = query.size

  const { data } = await http.get<Page<ProductSummary>>('/api/products', { params })
  return data
}

export async function fetchProduct(id: number): Promise<ProductDetail> {
  const { data } = await http.get<ProductDetail>(`/api/products/${id}`)
  return data
}

export async function fetchCategories(): Promise<Category[]> {
  const { data } = await http.get<Category[]>('/api/categories')
  return data
}
