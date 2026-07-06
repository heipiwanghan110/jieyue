package com.jieyue.ordercommission.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderAttachmentRepository extends JpaRepository<OrderAttachment, Long> {

    List<OrderAttachment> findByOrderLineIdOrderByUploadedAtDesc(Long orderLineId);

    Optional<OrderAttachment> findByIdAndOrderLineId(Long id, Long orderLineId);

    long countByOrderLineId(Long orderLineId);

    @Query("SELECT a.orderLineId, COUNT(a) FROM OrderAttachment a WHERE a.orderLineId IN :lineIds GROUP BY a.orderLineId")
    List<Object[]> countByOrderLineIds(@Param("lineIds") Collection<Long> lineIds);
}
