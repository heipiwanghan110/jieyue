package com.jieyue.ordercommission.importbatch;

public record ImportErrorResponse(
        int rowNum,
        String field,
        String rawValue,
        String message
) {
    public static ImportErrorResponse from(ImportError error) {
        return new ImportErrorResponse(
                error.getRowNum(),
                error.getField(),
                error.getRawValue(),
                error.getMessage()
        );
    }
}
