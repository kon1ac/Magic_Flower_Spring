package com.magic.flower.repository;

import com.magic.flower.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByIsActiveTrue();
    List<Category> findByParentCategoryIsNull();
    List<Category> findByParentCategoryCategoryId(Long parentId);
}