package com.mallpractice.application.catalog;

import com.mallpractice.domain.catalog.ProductNotFoundException;
import com.mallpractice.domain.catalog.ProductStatus;
import com.mallpractice.infrastructure.catalog.CategoryRepository;
import com.mallpractice.infrastructure.catalog.ProductEntity;
import com.mallpractice.infrastructure.catalog.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 商品目录只读应用服务。承载：对外 1-based↔Spring Data 0-based 转换、排序白名单映射、
 * 关键词裁剪、可见性(ACTIVE)过滤、领域→DTO 组装。
 */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    static final int DEFAULT_PAGE = 1;
    static final int DEFAULT_SIZE = 12;
    static final int MAX_SIZE = 100;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public CatalogService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    /**
     * 分页浏览上架商品，支持名称模糊过滤、分类筛选与白名单排序。
     *
     * @param keyword    名称模糊关键词；null/空白视为不过滤
     * @param categoryId 分类筛选；null 视为不过滤
     * @param sort       对外排序参数；非白名单值回退默认
     * @param page       对外 1-based 页码；小于 1 归一为 1
     * @param size       每页数量；缺省 12，上限 100
     */
    public PageDto<ProductSummaryDto> listProducts(String keyword, Long categoryId, String sort,
                                                   Integer page, Integer size) {
        String normalizedKeyword = normalizeKeyword(keyword);
        Pageable pageable = toPageable(page, size, CatalogSort.from(sort));

        Page<ProductEntity> result =
                productRepository.search(ProductStatus.ACTIVE, normalizedKeyword, categoryId, pageable);

        List<ProductSummaryDto> items = result.getContent().stream()
                .map(ProductEntity::toDomain)
                .map(ProductSummaryDto::from)
                .toList();

        return new PageDto<>(
                items,
                pageable.getPageNumber() + 1, // 转回对外 1-based
                pageable.getPageSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    /** 获取单个上架商品详情；不存在或已下架抛 {@link ProductNotFoundException}。 */
    public ProductDetailDto getProduct(Long id) {
        return productRepository.findByIdAndStatus(id, ProductStatus.ACTIVE)
                .map(ProductEntity::toDomain)
                .map(ProductDetailDto::from)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    /** 返回全部分类（按名称升序）；无分类时返回空列表。 */
    public List<CategoryDto> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(e -> CategoryDto.from(e.toDomain()))
                .toList();
    }

    /** 关键词裁剪；null/空白归一为空串（表示不过滤，'%%' 匹配全部）。 */
    private static String normalizeKeyword(String keyword) {
        return keyword == null ? "" : keyword.trim();
    }

    private static Pageable toPageable(Integer page, Integer size, CatalogSort sort) {
        int safePage = (page == null || page < DEFAULT_PAGE) ? DEFAULT_PAGE : page;
        int safeSize = (size == null || size < 1) ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        return PageRequest.of(safePage - 1, safeSize, sort.toSort()); // 1-based → 0-based
    }
}
