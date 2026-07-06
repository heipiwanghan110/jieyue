package com.jieyue.ordercommission.salesgroupperson;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SalesGroupPersonRepository extends JpaRepository<SalesGroupPerson, Long> {

    @Query("""
            SELECT p FROM SalesGroupPerson p
            WHERE (:salesGroup IS NULL OR :salesGroup = '' OR p.salesGroup = :salesGroup)
              AND (:personName IS NULL OR :personName = '' OR LOWER(p.personName) LIKE LOWER(CONCAT('%', :personName, '%')))
            ORDER BY p.salesGroup ASC, p.id DESC
            """)
    Page<SalesGroupPerson> search(
            @Param("salesGroup") String salesGroup,
            @Param("personName") String personName,
            Pageable pageable
    );

    @Query("""
            SELECT COUNT(p) > 0 FROM SalesGroupPerson p
            WHERE LOWER(p.personName) = LOWER(:personName)
              AND p.salesGroup <> :salesGroup
              AND (:excludeId IS NULL OR p.id <> :excludeId)
            """)
    boolean existsInOtherSalesGroup(
            @Param("personName") String personName,
            @Param("salesGroup") String salesGroup,
            @Param("excludeId") Long excludeId
    );

    @Query("""
            SELECT p.salesGroup AS salesGroup,
                   COALESCE(SUM(p.salary), 0) AS salaryTotal,
                   COALESCE(SUM(p.rent), 0) AS rentTotal,
                   COALESCE(SUM(p.otherExpense), 0) AS otherExpenseTotal,
                   COALESCE(SUM(p.taxAmount), 0) AS taxAmountTotal
            FROM SalesGroupPerson p
            GROUP BY p.salesGroup
            """)
    List<SalesGroupPersonExpenseAggregate> aggregateExpensesBySalesGroup();
}
