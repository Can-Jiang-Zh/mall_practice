// 共享类型：商品目录。与后端 DTO 对齐（见 add-product-catalog spec/design）。

/** 列表排序白名单，对应后端 sort 参数。 */
export type SortOption = 'default' | 'priceAsc' | 'priceDesc'

/** 分类（筛选下拉用）。 */
export interface Category {
  id: number
  name: string
}

/** 商品列表项。以 inStock 布尔表达可售状态，不含精确库存。 */
export interface ProductSummary {
  id: number
  name: string
  price: number
  imageUrl: string | null
  inStock: boolean
  categoryId: number
  categoryName: string
}

/** 商品详情。含精确库存 stock。 */
export interface ProductDetail {
  id: number
  name: string
  description: string | null
  price: number
  imageUrl: string | null
  stock: number
  inStock: boolean
  categoryId: number
  categoryName: string
  createdAt: string
}

/** 分页响应封装，page 为 1-based。 */
export interface Page<T> {
  items: T[]
  page: number
  size: number
  total: number
  totalPages: number
}

/** 列表查询参数。 */
export interface ProductQuery {
  keyword?: string
  categoryId?: number | null
  sort?: SortOption
  page?: number
  size?: number
}
