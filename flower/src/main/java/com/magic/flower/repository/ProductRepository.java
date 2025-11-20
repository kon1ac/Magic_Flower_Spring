package com.magic.flower.repository;

import com.magic.flower.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Basic queries
    List<Product> findByIsActiveTrue();
    Page<Product> findByIsActiveTrue(Pageable pageable);

    List<Product> findByCategoryCategoryIdAndIsActiveTrue(Long categoryId);
    List<Product> findByStockQuantityGreaterThanAndIsActiveTrue(Integer quantity);

    // Advanced queries
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND " +
            "(LOWER(p.productName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Product> searchProducts(@Param("keyword") String keyword);

    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.price BETWEEN :minPrice AND :maxPrice")
    List<Product> findByPriceRange(@Param("minPrice") Double minPrice, @Param("maxPrice") Double maxPrice);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.isActive = true")
    Long countByIsActiveTrue();

    @Query("SELECT p FROM Product p WHERE p.isActive = true ORDER BY p.createdAt DESC")
    List<Product> findNewestProducts(Pageable pageable);

    // Supplier related
    List<Product> findBySupplierSupplierIdAndIsActiveTrue(Long supplierId);
}