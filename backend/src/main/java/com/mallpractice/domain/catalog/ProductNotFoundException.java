package com.mallpractice.domain.catalog;

/**
 * 请求的商品对普通用户不可见——不存在，或处于下架状态。
 * 两种情形合并为同一异常，避免向外透露商品是否存在。
 */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(Long id) {
        super("Product not visible: " + id);
    }
}
