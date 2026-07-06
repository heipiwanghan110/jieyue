package com.jieyue.ordercommission.noorderdelivery;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NoOrderDeliveryRequest(
        LocalDate deliveryDate,
        String salesGroup,
        Long customerId,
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
        String assignee,
        String status,
        BigDecimal costPrice,
        String attachmentNote,
        Long supplierId,
        String supplierContact,
        String supplierContactInfo,
        String remarks
) {
}
