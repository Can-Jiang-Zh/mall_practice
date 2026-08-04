package com.mallpractice.catalog;

import com.mallpractice.application.catalog.CatalogService;
import com.mallpractice.application.catalog.PageDto;
import com.mallpractice.domain.catalog.ProductNotFoundException;
import com.mallpractice.domain.catalog.ProductStatus;
import com.mallpractice.infrastructure.catalog.CategoryRepository;
import com.mallpractice.infrastructure.catalog.ProductEntity;
import com.mallpractice.infrastructure.catalog.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

/**
 * CatalogService 纯单元测试（Mockito，无需 DB/Docker）。
 * 覆盖集成测试不易触达的分支：空分类、未命中详情、以及分页 1-based 回显。
 */
@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @InjectMocks
    private CatalogService catalogService;

    @Test
    void listCategoriesReturnsEmptyListWhenNoneExist() {
        when(categoryRepository.findAllByOrderByNameAsc()).thenReturn(List.of());

        assertThat(catalogService.listCategories()).isEmpty();
    }

    @Test
    void getProductThrowsWhenNotVisible() {
        when(productRepository.findByIdAndStatus(999L, ProductStatus.ACTIVE))
                .thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> catalogService.getProduct(999L))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void listProductsEchoesOneBasedPageAndSize() {
        // 返回空页，但保留传入的 Pageable，用于验证 1-based↔0-based 转换与回显
        when(productRepository.search(eq(ProductStatus.ACTIVE), anyString(), isNull(), any(Pageable.class)))
                .thenAnswer(inv -> {
                    Pageable p = inv.getArgument(3);
                    return new PageImpl<ProductEntity>(List.of(), p, 0);
                });

        PageDto<?> result = catalogService.listProducts(null, null, null, 3, 20);

        assertThat(result.page()).isEqualTo(3); // 对外 1-based 回显（内部 PageRequest 为 page 2）
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.total()).isZero();
        assertThat(result.items()).isEmpty();
    }
}
