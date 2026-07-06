package com.jieyue.ordercommission.supplier;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SupplierRequest(
        @NotBlank String supplierName,
        String contactPerson,
        String contactInfo,
        String mainCategory,
        @NotNull SupplierStatus status,
        String remarks
) {
}
