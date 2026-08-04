package com.mallpractice.infrastructure.catalog;

import com.mallpractice.domain.catalog.Product;
import com.mallpractice.domain.catalog.ProductStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 商品 JPA 实体。仅在 infrastructure 层使用，不对外暴露；映射与 V2 迁移严格一致。
 * 分类采用 EAGER，避免映射到领域模型时的懒加载问题（分类表极小）。
 */
@Entity
@Table(name = "product")
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "stock", nullable = false)
    private int stock;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProductStatus status;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private CategoryEntity category;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ProductEntity() {
        // JPA
    }

    public Product toDomain() {
        return new Product(
                id,
                name,
                description,
                price,
                imageUrl,
                stock,
                status,
                category.getId(),
                category.getName(),
                createdAt);
    }

    public Long getId() {
        return id;
    }
}
