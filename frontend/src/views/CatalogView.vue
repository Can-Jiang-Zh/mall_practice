<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useCatalogStore } from '@/stores/catalog'
import type { SortOption } from '@/types/catalog'

const store = useCatalogStore()
const {
  items, page, total, size,
  loading, error,
  categoryId, sort, categories,
  isEmptyCatalog, isEmptyFiltered,
} = storeToRefs(store)

// 搜索框的本地输入，回车/点击后才提交，避免每次按键都请求。
const keywordInput = ref('')

onMounted(() => {
  void store.loadCategories()
  void store.loadProducts()
})

function submitSearch() {
  store.applyFilters({ keyword: keywordInput.value })
}

function onCategoryChange(value: number | null) {
  store.applyFilters({ categoryId: value ?? null })
}

function onSortChange(value: SortOption) {
  store.applyFilters({ sort: value })
}

function onClearFilters() {
  keywordInput.value = ''
  store.clearFilters()
}

function priceText(price: number): string {
  return `￥${price.toFixed(2)}`
}
</script>

<template>
  <main class="catalog">
    <h1>商品目录</h1>

    <!-- 筛选栏 -->
    <div class="toolbar">
      <el-input
        v-model="keywordInput"
        class="search"
        placeholder="按商品名称搜索"
        clearable
        data-testid="search-input"
        @keyup.enter="submitSearch"
        @clear="submitSearch"
      />
      <el-button type="primary" data-testid="search-btn" @click="submitSearch">搜索</el-button>

      <el-select
        :model-value="categoryId"
        class="category"
        placeholder="全部分类"
        clearable
        data-testid="category-select"
        @update:model-value="onCategoryChange"
      >
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>

      <el-select
        :model-value="sort"
        class="sort"
        data-testid="sort-select"
        @update:model-value="onSortChange"
      >
        <el-option label="默认" value="default" />
        <el-option label="价格从低到高" value="priceAsc" />
        <el-option label="价格从高到低" value="priceDesc" />
      </el-select>
    </div>

    <!-- 三态 / 四态 -->
    <p v-if="loading" class="state loading" role="status" data-testid="state-loading">正在加载商品…</p>

    <div v-else-if="error" class="state error" role="alert" data-testid="state-error">
      <p>加载失败：{{ error }}</p>
      <el-button data-testid="retry-btn" @click="store.loadProducts()">重试</el-button>
    </div>

    <p
      v-else-if="isEmptyCatalog"
      class="state empty"
      data-testid="state-empty-catalog"
    >
      暂无商品
    </p>

    <div
      v-else-if="isEmptyFiltered"
      class="state empty"
      data-testid="state-empty-filtered"
    >
      <p>没有找到匹配的商品</p>
      <el-button data-testid="clear-filters-btn" @click="onClearFilters">清除筛选</el-button>
    </div>

    <template v-else>
      <ul class="grid" data-testid="product-grid">
        <li v-for="p in items" :key="p.id" class="card" data-testid="product-card">
          <router-link :to="{ name: 'product-detail', params: { id: p.id } }" class="card-link">
            <div class="thumb">
              <img v-if="p.imageUrl" :src="p.imageUrl" :alt="p.name" />
              <div v-else class="placeholder" data-testid="image-placeholder">暂无图片</div>
            </div>
            <div class="info">
              <p class="name">{{ p.name }}</p>
              <p class="price">{{ priceText(p.price) }}</p>
              <span v-if="!p.inStock" class="sold-out" data-testid="sold-out-tag">售罄</span>
            </div>
          </router-link>
          <el-button
            class="add-cart"
            type="primary"
            :disabled="!p.inStock"
            data-testid="add-cart-btn"
          >
            {{ p.inStock ? '加入购物车' : '已售罄' }}
          </el-button>
        </li>
      </ul>

      <el-pagination
        class="pager"
        layout="prev, pager, next, total"
        :current-page="page"
        :page-size="size"
        :total="total"
        data-testid="pager"
        @current-change="store.setPage"
      />
    </template>
  </main>
</template>

<style scoped>
.catalog {
  max-width: 1080px;
  margin: 2rem auto;
  font-family: system-ui, sans-serif;
}
.toolbar {
  display: flex;
  gap: 0.75rem;
  align-items: center;
  margin-bottom: 1.5rem;
  flex-wrap: wrap;
}
.search {
  max-width: 280px;
}
.state {
  padding: 2rem;
  text-align: center;
  font-size: 1.05rem;
}
.state.error {
  color: #a8071a;
}
.state.empty {
  color: #666;
}
.grid {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 1rem;
}
.card {
  border: 1px solid #eee;
  border-radius: 8px;
  padding: 0.75rem;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.card-link {
  text-decoration: none;
  color: inherit;
}
.thumb {
  aspect-ratio: 1;
  background: #fafafa;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  overflow: hidden;
}
.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.placeholder {
  color: #bbb;
  font-size: 0.9rem;
}
.name {
  font-weight: 600;
  margin: 0.25rem 0;
}
.price {
  color: #a8071a;
  margin: 0;
}
.sold-out {
  display: inline-block;
  margin-top: 0.25rem;
  font-size: 0.8rem;
  color: #999;
  border: 1px solid #ddd;
  border-radius: 4px;
  padding: 0 0.4rem;
}
.pager {
  margin-top: 1.5rem;
  justify-content: center;
}
</style>
