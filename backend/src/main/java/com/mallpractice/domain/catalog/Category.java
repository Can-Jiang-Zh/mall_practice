package com.mallpractice.domain.catalog;

import java.time.Instant;

/**
 * 分类领域模型（扁平分类）。不可变，脱离 JPA 实体。
 */
public record Category(Long id, String name, Instant createdAt) {

    public Category {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("分类名称不能为空");
        }
    }
}
