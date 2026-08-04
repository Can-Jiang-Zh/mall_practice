package com.mallpractice.application.catalog;

import java.util.List;

/**
 * 分页响应封装。{@code page} 为对外 1-based 页码。
 */
public record PageDto<T>(
        List<T> items,
        int page,
        int size,
        long total,
        int totalPages) {
}
