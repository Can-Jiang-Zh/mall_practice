package com.mallpractice.interfaces.catalog;

import com.mallpractice.domain.catalog.ProductNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 目录端点的错误处理，输出 RFC 7807 风格结构化错误体。
 * 商品不存在与已下架合并为同一 404，响应不透露商品是否存在。
 */
@RestControllerAdvice(basePackages = "com.mallpractice.interfaces.catalog")
public class CatalogExceptionHandler {

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Product Not Found");
        problem.setDetail("请求的商品不存在。"); // 有意保持中性：不区分不存在 / 已下架
        return problem;
    }
}
