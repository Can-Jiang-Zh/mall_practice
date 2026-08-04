package com.mallpractice.application.catalog;

import com.mallpractice.domain.catalog.Product;

import java.math.BigDecimal;

/**
 * 商品列表项 DTO。以 {@code inStock} 布尔表达可售状态，<b>不</b>暴露精确库存。
 */
public record ProductSummaryDto(
        Long id,
        String name,
        BigDecimal price,
        String imageUrl,
        boolean inStock,
        Long categoryId,
        String categoryName) {

    public static ProductSummaryDto from(Product p) {
        return new ProductSummaryDto(
                p.id(), p.name(), p.price(), p.imageUrl(), p.inStock(), p.categoryId(), p.categoryName());
    }
}
