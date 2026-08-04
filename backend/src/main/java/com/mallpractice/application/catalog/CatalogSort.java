package com.mallpractice.application.catalog;

import org.springframework.data.domain.Sort;

/**
 * 商品列表排序白名单。非白名单/缺省值一律回退 {@link #DEFAULT}，
 * 防止任意字段排序或内部列暴露。仅支持单字段排序。
 */
public enum CatalogSort {

    DEFAULT(Sort.by(Sort.Direction.DESC, "createdAt")),
    PRICE_ASC(Sort.by(Sort.Direction.ASC, "price")),
    PRICE_DESC(Sort.by(Sort.Direction.DESC, "price"));

    private final Sort sort;

    CatalogSort(Sort sort) {
        this.sort = sort;
    }

    public Sort toSort() {
        return sort;
    }

    /** 将对外参数值映射为白名单枚举；未知/空值回退 DEFAULT。 */
    public static CatalogSort from(String raw) {
        if (raw == null) {
            return DEFAULT;
        }
        return switch (raw.trim()) {
            case "priceAsc" -> PRICE_ASC;
            case "priceDesc" -> PRICE_DESC;
            default -> DEFAULT;
        };
    }
}
