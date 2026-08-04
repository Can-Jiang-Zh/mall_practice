import { createRouter, createWebHistory } from 'vue-router'
import HealthView from '@/views/HealthView.vue'
import CatalogView from '@/views/CatalogView.vue'
import ProductDetailView from '@/views/ProductDetailView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/products' },
    { path: '/products', name: 'catalog', component: CatalogView },
    { path: '/products/:id', name: 'product-detail', component: ProductDetailView, props: true },
    { path: '/health', name: 'health', component: HealthView },
  ],
})

export default router
