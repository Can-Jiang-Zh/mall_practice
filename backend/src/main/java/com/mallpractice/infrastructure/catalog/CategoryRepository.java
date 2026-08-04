package com.mallpractice.infrastructure.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 分类持久化。仅读：按名称升序返回全部分类。
 */
public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {

    List<CategoryEntity> findAllByOrderByNameAsc();
}
