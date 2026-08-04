package com.mallpractice.interfaces.catalog;

import com.mallpractice.application.catalog.CatalogService;
import com.mallpractice.application.catalog.PageDto;
import com.mallpractice.application.catalog.ProductDetailDto;
import com.mallpractice.application.catalog.ProductSummaryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品目录只读端点。仅暴露 DTO，不暴露 JPA 实体。
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final CatalogService catalogService;

    public ProductController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public PageDto<ProductSummaryDto> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return catalogService.listProducts(keyword, categoryId, sort, page, size);
    }

    @GetMapping("/{id}")
    public ProductDetailDto detail(@PathVariable Long id) {
        return catalogService.getProduct(id);
    }
}
