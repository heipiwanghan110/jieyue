package com.jieyue.ordercommission.order;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderLineCreateRequest(
        Long customerId,
        LocalDate orderDate,
        LocalDate invoiceDate,
        String salesGroup,
        String customerOrderDept,
        String customerOrderContact,
        String customerPurchaser,
        String poNo1,
        String poNo2,
        String poNo3,
        String customerPartNo,
        String productId,
        String skuCode,
        String customerDescription,
        String productName,
        String model,
        String brand,
        BigDecimal quantity,
        String unit,
        BigDecimal salesPrice,
        BigDecimal costPrice,
        String assignee,
        String status,
        Long supplierId,
        String attachmentNote,
        String remarks
) {
}
