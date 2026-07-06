package com.jieyue.ordercommission.invoiceinfo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record InvoiceInfoResponse(
        Long id,
        LocalDateTime recordDate,
        String orderNo,
        String productId,
        String productName,
        String brand,
        String model,
        BigDecimal quantity,
        String unit,
        BigDecimal salesPrice,
        BigDecimal salesPriceTaxInclusive,
        BigDecimal salesAmount,
        BigDecimal salesAmountTaxInclusive,
        BigDecimal taxRate,
        LocalDate invoiceDate,
        String status,
        String statusLabel,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean orderLinked
) {
    public static InvoiceInfoResponse from(InvoiceInfo entity) {
        return from(entity, false);
    }

    public static InvoiceInfoResponse from(InvoiceInfo entity, boolean orderLinked) {
        InvoiceInfoStatus status = InvoiceInfoStatusSupport.resolve(entity, orderLinked);
        return new InvoiceInfoResponse(
                entity.getId(),
                entity.getRecordDate(),
                entity.getOrderNo(),
                entity.getProductId(),
                entity.getProductName(),
                entity.getBrand(),
                entity.getModel(),
                entity.getQuantity(),
                entity.getUnit(),
                entity.getSalesPrice(),
                entity.getSalesPriceTaxInclusive(),
                entity.getSalesAmount(),
                entity.getSalesAmountTaxInclusive(),
                InvoiceInfoTaxRate.FIXED,
                entity.getInvoiceDate(),
                status.name(),
                status.getLabel(),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                orderLinked
        );
    }
}
