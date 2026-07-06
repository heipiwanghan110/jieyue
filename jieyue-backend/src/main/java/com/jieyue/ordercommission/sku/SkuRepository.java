package com.jieyue.ordercommission.sku;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SkuRepository extends JpaRepository<Sku, Long> {

    Optional<Sku> findByCustomerPartNoAndProductId(String customerPartNo, String productId);

    Optional<Sku> findFirstByCustomerPartNo(String customerPartNo);

    Optional<Sku> findFirstByProductId(String productId);

    @Query("""
            SELECT s FROM Sku s
            WHERE (:productId IS NULL OR :productId = '' OR LOWER(s.productId) LIKE LOWER(CONCAT('%', :productId, '%')))
              AND (:partNo IS NULL OR :partNo = '' OR LOWER(s.customerPartNo) LIKE LOWER(CONCAT('%', :partNo, '%')))
              AND (:productName IS NULL OR :productName = '' OR LOWER(s.productName) LIKE LOWER(CONCAT('%', :productName, '%')))
              AND (:model IS NULL OR :model = '' OR LOWER(s.model) LIKE LOWER(CONCAT('%', :model, '%')))
              AND (:brand IS NULL OR :brand = '' OR LOWER(s.brand) LIKE LOWER(CONCAT('%', :brand, '%')))
            ORDER BY s.id DESC
            """)
    Page<Sku> search(
            @Param("productId") String productId,
            @Param("partNo") String partNo,
            @Param("productName") String productName,
            @Param("model") String model,
            @Param("brand") String brand,
            Pageable pageable
    );
}
