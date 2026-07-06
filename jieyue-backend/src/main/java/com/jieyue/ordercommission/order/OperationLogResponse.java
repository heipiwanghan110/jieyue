package com.jieyue.ordercommission.order;

import java.time.LocalDateTime;

public record OperationLogResponse(
        Long id,
        String entityType,
        String entityTypeLabel,
        Long entityId,
        String fieldName,
        String actionLabel,
        String oldValue,
        String newValue,
        String operatorName,
        LocalDateTime createdAt
) {
    public static OperationLogResponse from(OperationLog log) {
        return new OperationLogResponse(
                log.getId(),
                log.getEntityType(),
                OperationLogSupport.entityTypeLabel(log.getEntityType()),
                log.getEntityId(),
                log.getFieldName(),
                OperationLogSupport.actionLabel(log.getFieldName()),
                OperationLogSupport.formatValue(log.getFieldName(), log.getOldValue()),
                OperationLogSupport.formatValue(log.getFieldName(), log.getNewValue()),
                log.getOperatorName(),
                log.getCreatedAt()
        );
    }
}
