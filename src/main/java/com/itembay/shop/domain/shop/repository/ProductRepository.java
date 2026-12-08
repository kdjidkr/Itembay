package com.itembay.shop.domain.shop.repository;

import com.itembay.shop.domain.shop.entity.Product;
import com.itembay.shop.domain.shop.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            SELECT p
            FROM Product p
            WHERE p.status = :status
              AND (:category IS NULL OR p.category = :category)
              AND (
                  :keyword IS NULL
                  OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY p.id DESC
            """)
    Page<Product> searchProducts(
            @Param("status") ProductStatus status,
            @Param("category") String category,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
