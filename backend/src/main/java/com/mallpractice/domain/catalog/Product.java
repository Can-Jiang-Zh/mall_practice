package com.mallpractice.domain.catalog;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 商品领域模型。不可变，脱离 JPA 实体，携带其所属分类的冗余展示信息（id + 名称）。
 * 在构造时强制业务不变量：价格必须 &gt; 0，库存不可为负。
 */
public record Product(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String imageUrl,
        int stock,
        ProductStatus status,
        Long categoryId,
        String categoryName,
        Instant createdAt) {

    public Product {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("商品名称不能为空");
        }
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("商品价格必须大于 0");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("商品库存不能为负");
        }
        if (status == null) {
            throw new IllegalArgumentException("商品状态不能为空");
        }
    }

    /** 是否有货：库存大于 0。列表以此派生 inStock 布尔，不暴露精确库存。 */
    public boolean inStock() {
        return stock > 0;
    }
}
