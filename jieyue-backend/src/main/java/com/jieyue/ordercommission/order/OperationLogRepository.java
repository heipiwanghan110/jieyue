package com.jieyue.ordercommission.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OperationLogRepository extends JpaRepository<OperationLog, Long> {

    List<OperationLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, Long entityId);

    @Query("""
            SELECT l FROM OperationLog l
            WHERE (:entityType IS NULL OR l.entityType = :entityType)
              AND (:operatorName IS NULL OR LOWER(l.operatorName) LIKE LOWER(CONCAT('%', :operatorName, '%')))
              AND (:action IS NULL OR l.fieldName = :action)
            ORDER BY l.createdAt DESC, l.id DESC
            """)
    Page<OperationLog> search(
            @Param("entityType") String entityType,
            @Param("operatorName") String operatorName,
            @Param("action") String action,
            Pageable pageable
    );
}
