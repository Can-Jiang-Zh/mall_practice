<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useCatalogStore } from '@/stores/catalog'

const route = useRoute()
const store = useCatalogStore()
const { detail, detailLoading, detailError, detailNotFound } = storeToRefs(store)

// 图片加载失败标志；每次切换商品时重置。
const imageFailed = ref(false)

function load() {
  imageFailed.value = false
  const id = Number(route.params.id)
  // 仅正整数为合法商品标识；NaN/0/负数/小数直接判「不存在」，不发请求。
  if (Number.isInteger(id) && id > 0) {
    void store.loadDetail(id)
  } else {
    store.showDetailNotFound()
  }
}

// 监听路由参数：覆盖首次进入与商品间导航（组件复用）两种触发。
watch(() => route.params.id, load, { immediate: true })

function priceText(price: number): string {
  return `￥${price.toFixed(2)}`
}
</script>

<template>
  <main class="detail">
    <router-link :to="{ name: 'catalog' }" class="back">← 返回商品目录</router-link>

    <p v-if="detailLoading" class="state loading" role="status" data-testid="state-loading">
      正在加载商品详情…
    </p>

    <p
      v-else-if="detailNotFound"
      class="state notfound"
      role="alert"
      data-testid="state-notfound"
    >
      商品不存在或已下架
    </p>

    <div v-else-if="detailError" class="state error" role="alert" data-testid="state-error">
      <p>加载失败：{{ detailError }}</p>
      <el-button data-testid="retry-btn" @click="load">重试</el-button>
    </div>

    <article v-else-if="detail" class="content" data-testid="product-detail">
      <div class="media">
        <img
          v-if="detail.imageUrl && !imageFailed"
          :src="detail.imageUrl"
          :alt="detail.name"
          @error="imageFailed = true"
        />
        <div v-else class="placeholder" data-testid="image-placeholder">暂无图片</div>
      </div>

      <div class="meta">
        <p class="category">{{ detail.categoryName }}</p>
        <h1 class="name">{{ detail.name }}</h1>
        <p class="price">{{ priceText(detail.price) }}</p>

        <p class="stock" data-testid="stock">
          <template v-if="detail.inStock">库存：{{ detail.stock }} 件</template>
          <template v-else><span class="sold-out" data-testid="sold-out-tag">售罄</span></template>
        </p>

        <p class="description">{{ detail.description || '暂无描述' }}</p>

        <el-button
          type="primary"
          size="large"
          :disabled="!detail.inStock"
          data-testid="add-cart-btn"
        >
          {{ detail.inStock ? '加入购物车' : '已售罄' }}
        </el-button>
      </div>
    </article>
  </main>
</template>

<style scoped>
.detail {
  max-width: 960px;
  margin: 2rem auto;
  font-family: system-ui, sans-serif;
}
.back {
  display: inline-block;
  margin-bottom: 1rem;
  color: #409eff;
  text-decoration: none;
}
.state {
  padding: 3rem;
  text-align: center;
  font-size: 1.1rem;
}
.state.error {
  color: #a8071a;
}
.state.notfound {
  color: #666;
}
.content {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 2rem;
}
.media {
  aspect-ratio: 1;
  background: #fafafa;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.placeholder {
  color: #bbb;
}
.category {
  color: #999;
  margin: 0;
}
.name {
  margin: 0.5rem 0;
}
.price {
  color: #a8071a;
  font-size: 1.5rem;
  margin: 0.5rem 0;
}
.sold-out {
  color: #999;
  border: 1px solid #ddd;
  border-radius: 4px;
  padding: 0 0.5rem;
}
.description {
  color: #444;
  line-height: 1.6;
  margin: 1rem 0;
}
</style>
