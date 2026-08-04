package com.mallpractice.interfaces.catalog;

import com.mallpractice.domain.catalog.ProductNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 目录端点的错误处理，输出 RFC 7807 风格结构化错误体。
 * 商品不存在、已下架、以及非法格式的商品 id 合并为同一 404，响应不透露商品是否存在。
 */
@RestControllerAdvice(basePackages = "com.mallpractice.interfaces.catalog")
public class CatalogExceptionHandler {

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException ex) {
        return productNotFound();
    }

    /**
     * 路径变量 {@code id} 为非法格式（非数字、含小数点、或超出 {@code Long} 范围）时，
     * Spring 抛出 {@link MethodArgumentTypeMismatchException}。将其归一为与「商品不存在」
     * 完全一致的 404，不透露商品是否存在。其它参数（如列表端点的 categoryId/page/size）
     * 的类型不匹配交回框架默认处理，避免误报为「商品不存在」。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleIdTypeMismatch(MethodArgumentTypeMismatchException ex)
            throws MethodArgumentTypeMismatchException {
        if (!"id".equals(ex.getName())) {
            throw ex; // 非 id 路径变量的类型错误，落到框架默认处理（400）
        }
        return productNotFound();
    }

    private static ProblemDetail productNotFound() {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Product Not Found");
        problem.setDetail("请求的商品不存在。"); // 有意保持中性：不区分不存在 / 已下架 / 非法 id
        return problem;
    }
}
