package com.mallpractice.interfaces.catalog;

import com.mallpractice.application.catalog.CatalogService;
import com.mallpractice.application.catalog.CategoryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类只读端点，供前端筛选下拉使用。
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CatalogService catalogService;

    public CategoryController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<CategoryDto> list() {
        return catalogService.listCategories();
    }
}
