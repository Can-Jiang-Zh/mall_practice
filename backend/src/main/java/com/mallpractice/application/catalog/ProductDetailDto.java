package com.mallpractice.application.catalog;

import com.mallpractice.domain.catalog.Product;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 商品详情 DTO。返回完整字段，含精确库存 {@code stock}。
 */
public record ProductDetailDto(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String imageUrl,
        int stock,
        boolean inStock,
        Long categoryId,
        String categoryName,
        Instant createdAt) {

    public static ProductDetailDto from(Product p) {
        return new ProductDetailDto(
                p.id(), p.name(), p.description(), p.price(), p.imageUrl(),
                p.stock(), p.inStock(), p.categoryId(), p.categoryName(), p.createdAt());
    }
}
