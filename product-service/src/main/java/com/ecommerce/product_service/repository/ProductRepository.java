package com.ecommerce.product_service.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.product_service.entity.Product;
import java.time.Instant;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByNameIgnoreCase(String name);

    List<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice);

    @Modifying
    @Query("delete from Product p where p.id = :productId")
    int deleteProductById(@Param("productId") Long productId);

    @Modifying
    @Query("update Product p set p.stockQuantity= p.stockQuantity-:quantity, p.version = p.version + 1, p.updatedAt = :now where p.id= :id and p.stockQuantity >= :quantity")
    int reduceStockQuantity(@Param("id") Long poductId, @Param("quantity") Integer quantity, @Param("now") Instant now);

    @Modifying
    @Query("update Product p set p.stockQuantity= p.stockQuantity+:quantity, p.version = p.version + 1, p.updatedAt = :now where p.id= :id")
    int restoreStockQuantity(@Param("id") Long poductId, @Param("quantity") Integer quantity, @Param("now") Instant now);
}
