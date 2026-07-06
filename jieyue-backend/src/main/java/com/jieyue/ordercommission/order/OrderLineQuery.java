package com.jieyue.ordercommission.order;

import java.time.LocalDate;

public record OrderLineQuery(
        Long customerId,
        String orderNo,
        String productId,
        String productName,
        String model,
        String brand,
        OrderLineStatus status,
        String assignee,
        String salesGroup,
        LocalDate orderDateFrom,
        LocalDate orderDateTo,
        LocalDate invoiceDateFrom,
        LocalDate invoiceDateTo,
        String invoiceCompletionStatus
) {
    public boolean hasInvoiceCompletionFilter() {
        return invoiceCompletionStatus != null && !invoiceCompletionStatus.isBlank();
    }
}
