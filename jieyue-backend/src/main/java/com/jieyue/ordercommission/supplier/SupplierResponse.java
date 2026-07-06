package com.jieyue.ordercommission.supplier;

public record SupplierResponse(
        Long id,
        String supplierName,
        String contactPerson,
        String contactInfo,
        String mainCategory,
        SupplierStatus status,
        String statusLabel,
        String remarks
) {
    public static SupplierResponse from(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getSupplierName(),
                supplier.getContactPerson(),
                supplier.getContactInfo(),
                supplier.getMainCategory(),
                supplier.getStatus(),
                supplier.getStatus().getLabel(),
                supplier.getRemarks()
        );
    }
}
