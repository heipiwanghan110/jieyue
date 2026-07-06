package com.jieyue.ordercommission.importbatch;

import java.time.LocalDateTime;
import java.util.List;

public record ImportBatchResponse(
        Long id,
        String batchNo,
        ImportBatchType type,
        int successCount,
        int failCount,
        LocalDateTime createdAt,
        List<ImportErrorResponse> errors
) {
    public static ImportBatchResponse from(ImportBatch batch, List<ImportErrorResponse> errors) {
        return new ImportBatchResponse(
                batch.getId(),
                batch.getBatchNo(),
                batch.getType(),
                batch.getSuccessCount(),
                batch.getFailCount(),
                batch.getCreatedAt(),
                errors
        );
    }
}
