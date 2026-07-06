package com.jieyue.ordercommission.invoiceinfo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface InvoiceInfoRepository extends JpaRepository<InvoiceInfo, Long> {

    List<InvoiceInfo> findByOrderNo(String orderNo);

    List<InvoiceInfo> findByOrderNoIn(Collection<String> orderNos);

    @Query("""
            SELECT i FROM InvoiceInfo i
            WHERE i.recordDate >= :start AND i.recordDate < :endExclusive
            ORDER BY i.recordDate ASC, i.id ASC
            """)
    List<InvoiceInfo> findByRecordDateRange(
            @Param("start") LocalDateTime start,
            @Param("endExclusive") LocalDateTime endExclusive
    );

    @Query("""
            SELECT i FROM InvoiceInfo i
            WHERE (:orderNo IS NULL OR :orderNo = '' OR LOWER(i.orderNo) LIKE LOWER(CONCAT('%', :orderNo, '%')))
              AND (:productId IS NULL OR :productId = '' OR LOWER(i.productId) LIKE LOWER(CONCAT('%', :productId, '%')))
              AND (:productName IS NULL OR :productName = '' OR LOWER(i.productName) LIKE LOWER(CONCAT('%', :productName, '%')))
              AND (:recordDateFrom IS NULL OR i.recordDate >= :recordDateFrom)
              AND (:recordDateTo IS NULL OR i.recordDate < :recordDateTo)
            ORDER BY i.recordDate DESC, i.id DESC
            """)
    Page<InvoiceInfo> search(
            @Param("orderNo") String orderNo,
            @Param("productId") String productId,
            @Param("productName") String productName,
            @Param("recordDateFrom") LocalDateTime recordDateFrom,
            @Param("recordDateTo") LocalDateTime recordDateTo,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM InvoiceInfo i
            WHERE (:orderNo IS NULL OR :orderNo = '' OR LOWER(i.orderNo) LIKE LOWER(CONCAT('%', :orderNo, '%')))
              AND (:productId IS NULL OR :productId = '' OR LOWER(i.productId) LIKE LOWER(CONCAT('%', :productId, '%')))
              AND (:productName IS NULL OR :productName = '' OR LOWER(i.productName) LIKE LOWER(CONCAT('%', :productName, '%')))
              AND (:recordDateFrom IS NULL OR i.recordDate >= :recordDateFrom)
              AND (:recordDateTo IS NULL OR i.recordDate < :recordDateTo)
            ORDER BY i.recordDate DESC, i.id DESC
            """)
    List<InvoiceInfo> searchAll(
            @Param("orderNo") String orderNo,
            @Param("productId") String productId,
            @Param("productName") String productName,
            @Param("recordDateFrom") LocalDateTime recordDateFrom,
            @Param("recordDateTo") LocalDateTime recordDateTo
    );
}
