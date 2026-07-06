package com.jieyue.ordercommission.noorderdelivery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record NoOrderDeliveryResponse(
        Long id,
        LocalDate deliveryDate,
        String salesGroup,
        Long customerId,
        String customerName,
        String customerOrderDept,
        String customerOrderContact,
        String customerPurchaser,
        String customerPartNo,
        String productId,
        String customerDescription,
        String productName,
        String model,
        String brand,
        BigDecimal quantity,
        String unit,
        BigDecimal salesPrice,
        BigDecimal salesAmount,
        String assignee,
        String status,
        BigDecimal costPrice,
        BigDecimal costAmount,
        String attachmentNote,
        Long supplierId,
        String supplierName,
        String supplierContact,
        String supplierContactInfo,
        String remarks,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
