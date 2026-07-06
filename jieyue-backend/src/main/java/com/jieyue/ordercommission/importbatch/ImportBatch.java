package com.jieyue.ordercommission.importbatch;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "import_batches")
public class ImportBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String batchNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ImportBatchType type;

    @Column(nullable = false)
    private int successCount;

    @Column(nullable = false)
    private int failCount;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected ImportBatch() {
    }

    public ImportBatch(String batchNo, ImportBatchType type, int successCount, int failCount, LocalDateTime createdAt) {
        this.batchNo = batchNo;
        this.type = type;
        this.successCount = successCount;
        this.failCount = failCount;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public ImportBatchType getType() {
        return type;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
