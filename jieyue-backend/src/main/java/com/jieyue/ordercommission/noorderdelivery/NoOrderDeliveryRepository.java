package com.jieyue.ordercommission.noorderdelivery;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NoOrderDeliveryRepository extends JpaRepository<NoOrderDeliveryRecord, Long> {

    @Query("""
            SELECT r FROM NoOrderDeliveryRecord r
            WHERE (:salesGroup IS NULL OR :salesGroup = '' OR r.salesGroup = :salesGroup)
              AND (:customerId IS NULL OR r.customerId = :customerId)
              AND (:productId IS NULL OR :productId = '' OR r.productId = :productId)
              AND (:status IS NULL OR :status = '' OR r.status = :status)
            ORDER BY r.deliveryDate DESC, r.id DESC
            """)
    Page<NoOrderDeliveryRecord> search(
            @Param("salesGroup") String salesGroup,
            @Param("customerId") Long customerId,
            @Param("productId") String productId,
            @Param("status") String status,
            Pageable pageable
    );

    @Query("""
            SELECT r FROM NoOrderDeliveryRecord r
            WHERE (:salesGroup IS NULL OR :salesGroup = '' OR r.salesGroup = :salesGroup)
              AND (:customerId IS NULL OR r.customerId = :customerId)
              AND (:productId IS NULL OR :productId = '' OR r.productId = :productId)
              AND (:status IS NULL OR :status = '' OR r.status = :status)
            ORDER BY r.deliveryDate DESC, r.id DESC
            """)
    List<NoOrderDeliveryRecord> searchAll(
            @Param("salesGroup") String salesGroup,
            @Param("customerId") Long customerId,
            @Param("productId") String productId,
            @Param("status") String status
    );
}
