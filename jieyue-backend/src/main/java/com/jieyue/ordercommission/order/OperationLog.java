package com.jieyue.ordercommission.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "operation_logs")
public class OperationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String entityType;

    @Column(nullable = false)
    private Long entityId;

    @Column(length = 64)
    private String fieldName;

    @Column(length = 512)
    private String oldValue;

    @Column(length = 512)
    private String newValue;

    @Column(nullable = false, length = 64)
    private String operatorName;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected OperationLog() {
    }

    public OperationLog(
            String entityType,
            Long entityId,
            String fieldName,
            String oldValue,
            String newValue,
            String operatorName,
            LocalDateTime createdAt
    ) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.fieldName = fieldName;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.operatorName = operatorName;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getOldValue() {
        return oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
