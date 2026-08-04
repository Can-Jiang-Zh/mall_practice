package com.mallpractice.domain.catalog;

/**
 * 商品上下架状态。仅用于读路径可见性：普通用户只能看到 {@link #ACTIVE} 商品。
 * 切换状态的写接口留给后续 admin-product-management change。
 */
public enum ProductStatus {
    ACTIVE,
    INACTIVE
}
