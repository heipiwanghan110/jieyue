package com.jieyue.ordercommission.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.jieyue.ordercommission.dashboard.SalesGroupOrderStatisticsAggregate;
import com.jieyue.ordercommission.sku.SkuOrderSalesAggregate;

import java.time.LocalDate;
import java.util.List;

public interface OrderLineRepository extends JpaRepository<OrderLine, Long> {

    List<OrderLine> findByOrderGroupId(Long orderGroupId);

    @Query("""
            SELECT o FROM OrderLine o
            WHERE COALESCE(o.poNo1, '') = :poNo1
              AND COALESCE(o.poNo2, '') = :poNo2
              AND COALESCE(o.poNo3, '') = :poNo3
            ORDER BY o.id ASC
            """)
    List<OrderLine> findByExactPoNumbers(
            @Param("poNo1") String poNo1,
            @Param("poNo2") String poNo2,
            @Param("poNo3") String poNo3
    );

    @Query("""
            SELECT o FROM OrderLine o
            WHERE CONCAT(COALESCE(o.poNo1, ''), COALESCE(o.poNo2, '')) = :orderNo
            ORDER BY o.id ASC
            """)
    List<OrderLine> findByInvoiceOrderNo(@Param("orderNo") String orderNo);

    @Query("""
            SELECT o FROM OrderLine o
            LEFT JOIN OrderGroup g ON g.id = o.orderGroupId
            WHERE (:customerId IS NULL OR o.customerId = :customerId)
              AND (
                :orderNo IS NULL OR :orderNo = ''
                OR LOWER(o.poNo1) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(o.poNo2) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(o.poNo3) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(CONCAT(COALESCE(o.poNo1, ''), COALESCE(o.poNo2, ''))) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(CONCAT(CONCAT(CONCAT(CONCAT(COALESCE(o.poNo1, ''), '-'), COALESCE(o.poNo2, '')), '-'), COALESCE(o.poNo3, ''))) LIKE LOWER(CONCAT('%', :orderNo, '%'))
              )
              AND (:productId IS NULL OR :productId = '' OR LOWER(o.productId) LIKE LOWER(CONCAT('%', :productId, '%')))
              AND (:productName IS NULL OR :productName = '' OR LOWER(o.productName) LIKE LOWER(CONCAT('%', :productName, '%')))
              AND (:model IS NULL OR :model = '' OR LOWER(o.model) LIKE LOWER(CONCAT('%', :model, '%')))
              AND (:brand IS NULL OR :brand = '' OR LOWER(o.brand) LIKE LOWER(CONCAT('%', :brand, '%')))
              AND (:status IS NULL OR o.status = :status)
              AND (:assignee IS NULL OR :assignee = '' OR o.assignee = :assignee)
              AND (
                :salesGroup IS NULL OR :salesGroup = ''
                OR COALESCE(o.salesGroup, '') = :salesGroup
                OR (COALESCE(o.salesGroup, '') = '' AND COALESCE(g.salesGroup, '') = :salesGroup)
              )
              AND (:orderDateFrom IS NULL OR o.orderDate >= :orderDateFrom)
              AND (:orderDateTo IS NULL OR o.orderDate <= :orderDateTo)
              AND (:invoiceDateFrom IS NULL OR o.invoiceDate >= :invoiceDateFrom)
              AND (:invoiceDateTo IS NULL OR o.invoiceDate <= :invoiceDateTo)
            ORDER BY o.orderDate DESC, o.id DESC
            """)
    Page<OrderLine> search(
            @Param("customerId") Long customerId,
            @Param("orderNo") String orderNo,
            @Param("productId") String productId,
            @Param("productName") String productName,
            @Param("model") String model,
            @Param("brand") String brand,
            @Param("status") OrderLineStatus status,
            @Param("assignee") String assignee,
            @Param("salesGroup") String salesGroup,
            @Param("orderDateFrom") LocalDate orderDateFrom,
            @Param("orderDateTo") LocalDate orderDateTo,
            @Param("invoiceDateFrom") LocalDate invoiceDateFrom,
            @Param("invoiceDateTo") LocalDate invoiceDateTo,
            Pageable pageable
    );

    @Query("""
            SELECT o FROM OrderLine o
            LEFT JOIN OrderGroup g ON g.id = o.orderGroupId
            WHERE (:customerId IS NULL OR o.customerId = :customerId)
              AND (
                :orderNo IS NULL OR :orderNo = ''
                OR LOWER(o.poNo1) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(o.poNo2) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(o.poNo3) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(CONCAT(COALESCE(o.poNo1, ''), COALESCE(o.poNo2, ''))) LIKE LOWER(CONCAT('%', :orderNo, '%'))
                OR LOWER(CONCAT(CONCAT(CONCAT(CONCAT(COALESCE(o.poNo1, ''), '-'), COALESCE(o.poNo2, '')), '-'), COALESCE(o.poNo3, ''))) LIKE LOWER(CONCAT('%', :orderNo, '%'))
              )
              AND (:productId IS NULL OR :productId = '' OR LOWER(o.productId) LIKE LOWER(CONCAT('%', :productId, '%')))
              AND (:productName IS NULL OR :productName = '' OR LOWER(o.productName) LIKE LOWER(CONCAT('%', :productName, '%')))
              AND (:model IS NULL OR :model = '' OR LOWER(o.model) LIKE LOWER(CONCAT('%', :model, '%')))
              AND (:brand IS NULL OR :brand = '' OR LOWER(o.brand) LIKE LOWER(CONCAT('%', :brand, '%')))
              AND (:status IS NULL OR o.status = :status)
              AND (:assignee IS NULL OR :assignee = '' OR o.assignee = :assignee)
              AND (
                :salesGroup IS NULL OR :salesGroup = ''
                OR COALESCE(o.salesGroup, '') = :salesGroup
                OR (COALESCE(o.salesGroup, '') = '' AND COALESCE(g.salesGroup, '') = :salesGroup)
              )
              AND (:orderDateFrom IS NULL OR o.orderDate >= :orderDateFrom)
              AND (:orderDateTo IS NULL OR o.orderDate <= :orderDateTo)
              AND (:invoiceDateFrom IS NULL OR o.invoiceDate >= :invoiceDateFrom)
              AND (:invoiceDateTo IS NULL OR o.invoiceDate <= :invoiceDateTo)
            ORDER BY o.orderDate DESC, o.id DESC
            """)
    List<OrderLine> searchAll(
            @Param("customerId") Long customerId,
            @Param("orderNo") String orderNo,
            @Param("productId") String productId,
            @Param("productName") String productName,
            @Param("model") String model,
            @Param("brand") String brand,
            @Param("status") OrderLineStatus status,
            @Param("assignee") String assignee,
            @Param("salesGroup") String salesGroup,
            @Param("orderDateFrom") LocalDate orderDateFrom,
            @Param("orderDateTo") LocalDate orderDateTo,
            @Param("invoiceDateFrom") LocalDate invoiceDateFrom,
            @Param("invoiceDateTo") LocalDate invoiceDateTo
    );

    long countByStatus(OrderLineStatus status);

    long countByStatusAndAssignee(OrderLineStatus status, String assignee);

    long countByStatusAndSalesGroup(OrderLineStatus status, String salesGroup);

    @Query("""
            SELECT COUNT(o) FROM OrderLine o
            LEFT JOIN OrderGroup g ON g.id = o.orderGroupId
            WHERE o.status = :status
              AND (
                COALESCE(o.salesGroup, '') = :salesGroup
                OR (COALESCE(o.salesGroup, '') = '' AND COALESCE(g.salesGroup, '') = :salesGroup)
              )
            """)
    long countByStatusAndResolvedSalesGroup(
            @Param("status") OrderLineStatus status,
            @Param("salesGroup") String salesGroup
    );

    @Query("""
            SELECT o FROM OrderLine o
            WHERE o.customerId = :customerId
              AND o.productId = :productId
              AND o.quantity = :quantity
              AND (:poNo1 IS NULL OR :poNo1 = '' OR o.poNo1 = :poNo1)
              AND (:poNo2 IS NULL OR :poNo2 = '' OR o.poNo2 = :poNo2)
              AND (:poNo3 IS NULL OR :poNo3 = '' OR o.poNo3 = :poNo3)
              AND o.status IN :statuses
            """)
    List<OrderLine> findInvoiceCandidates(
            @Param("customerId") Long customerId,
            @Param("poNo1") String poNo1,
            @Param("poNo2") String poNo2,
            @Param("poNo3") String poNo3,
            @Param("productId") String productId,
            @Param("quantity") java.math.BigDecimal quantity,
            @Param("statuses") List<OrderLineStatus> statuses
    );

    List<OrderLine> findByStatusAndSettlementStatusAndInvoiceDateBetween(
            OrderLineStatus status,
            SettlementStatus settlementStatus,
            java.time.LocalDate start,
            java.time.LocalDate end
    );

    List<OrderLine> findByOrderDateBetween(java.time.LocalDate start, java.time.LocalDate end);

    boolean existsByCustomerId(Long customerId);

    boolean existsBySupplierId(Long supplierId);

    @Query("""
            SELECT
                   COALESCE(NULLIF(TRIM(o.customerPartNo), ''), '') AS customerPartNo,
                   COALESCE(NULLIF(TRIM(o.productId), ''), '') AS productId,
                   COUNT(o) AS salesCount,
                   COALESCE(SUM(o.salesAmount), 0) AS salesUntaxedTotal
            FROM OrderLine o
            WHERE o.status IS NULL OR o.status <> com.jieyue.ordercommission.order.OrderLineStatus.CUSTOMER_CANCELLED
            GROUP BY COALESCE(NULLIF(TRIM(o.customerPartNo), ''), ''), COALESCE(NULLIF(TRIM(o.productId), ''), '')
            """)
    List<SkuOrderSalesAggregate> aggregateSalesByPartNoAndProductId();

    @Query("""
            SELECT
                COALESCE(NULLIF(TRIM(o.salesGroup), ''), COALESCE(g.salesGroup, '')) AS salesGroup,
                COALESCE(SUM(
                    CASE WHEN o.orderDate >= :yearStart AND o.orderDate < :yearEnd
                              AND (o.status IS NULL OR o.status <> com.jieyue.ordercommission.order.OrderLineStatus.CUSTOMER_CANCELLED)
                         THEN COALESCE(o.salesAmount, o.salesPrice * o.quantity, 0)
                         ELSE 0 END), 0) AS annualOrderAmount,
                COALESCE(SUM(
                    CASE WHEN o.orderDate >= :monthStart AND o.orderDate < :monthEnd
                              AND (o.status IS NULL OR o.status <> com.jieyue.ordercommission.order.OrderLineStatus.CUSTOMER_CANCELLED)
                         THEN COALESCE(o.salesAmount, o.salesPrice * o.quantity, 0)
                         ELSE 0 END), 0) AS monthlyOrderAmount,
                COALESCE(SUM(
                    CASE WHEN o.status IS NULL OR o.status <> com.jieyue.ordercommission.order.OrderLineStatus.CUSTOMER_CANCELLED
                         THEN o.quantity ELSE 0 END), 0) AS totalOrderQuantity,
                COALESCE(SUM(
                    CASE WHEN o.orderDate >= :monthStart AND o.orderDate < :monthEnd
                              AND o.status IS NOT NULL
                              AND o.status <> com.jieyue.ordercommission.order.OrderLineStatus.CUSTOMER_CANCELLED
                         THEN o.quantity ELSE 0 END), 0) AS monthlyOrderQuantity,
                COALESCE(SUM(
                    CASE WHEN o.status IS NULL THEN 1 ELSE 0 END), 0) AS pendingOrderCount,
                COALESCE(SUM(
                    CASE WHEN o.orderDate >= :monthStart AND o.orderDate < :monthEnd
                              AND o.invoiceDate IS NOT NULL
                              AND (o.status IS NULL OR o.status <> com.jieyue.ordercommission.order.OrderLineStatus.CUSTOMER_CANCELLED)
                         THEN COALESCE(o.costAmount, o.costPrice * o.quantity, 0)
                         ELSE 0 END), 0) AS monthlyInvoicedPurchaseCost
            FROM OrderLine o
            LEFT JOIN OrderGroup g ON g.id = o.orderGroupId
            WHERE (:assignee IS NULL OR :assignee = '' OR o.assignee = :assignee)
              AND (
                :scopedSalesGroup IS NULL OR :scopedSalesGroup = ''
                OR COALESCE(NULLIF(TRIM(o.salesGroup), ''), COALESCE(g.salesGroup, '')) = :scopedSalesGroup
              )
            GROUP BY COALESCE(NULLIF(TRIM(o.salesGroup), ''), COALESCE(g.salesGroup, ''))
            """)
    List<SalesGroupOrderStatisticsAggregate> aggregateSalesGroupOrderStatistics(
            @Param("yearStart") LocalDate yearStart,
            @Param("yearEnd") LocalDate yearEnd,
            @Param("monthStart") LocalDate monthStart,
            @Param("monthEnd") LocalDate monthEnd,
            @Param("assignee") String assignee,
            @Param("scopedSalesGroup") String scopedSalesGroup
    );
}
