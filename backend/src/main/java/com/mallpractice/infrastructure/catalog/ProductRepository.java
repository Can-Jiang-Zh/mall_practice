package com.mallpractice.infrastructure.catalog;

import com.mallpractice.domain.catalog.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 商品持久化。仅读：可见性过滤（status）、可选名称模糊匹配、可选分类筛选，配合分页与排序。
 */
public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    /**
     * 按可见性状态 + 名称大小写不敏感模糊 + 可选分类分页查询。
     * keyword 传空串表示不过滤（{@code '%%'} 匹配全部）；categoryId 为 null 表示不按分类过滤。
     * 空串而非 null 是有意为之：避免 PostgreSQL 无法推断 null 绑定参数类型。排序由 {@link Pageable} 承载。
     */
    @Query("""
            SELECT p FROM ProductEntity p
            WHERE p.status = :status
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            """)
    Page<ProductEntity> search(@Param("status") ProductStatus status,
                               @Param("keyword") String keyword,
                               @Param("categoryId") Long categoryId,
                               Pageable pageable);

    /** 按 id 查询指定可见性状态的商品；用于详情端点仅返回上架商品。 */
    Optional<ProductEntity> findByIdAndStatus(Long id, ProductStatus status);
}
