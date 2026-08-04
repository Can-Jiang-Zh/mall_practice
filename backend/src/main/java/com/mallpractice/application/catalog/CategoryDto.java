package com.mallpractice.application.catalog;

import com.mallpractice.domain.catalog.Category;

/**
 * 分类 API DTO（筛选下拉用）。
 */
public record CategoryDto(Long id, String name) {

    public static CategoryDto from(Category category) {
        return new CategoryDto(category.id(), category.name());
    }
}
