package com.jieyue.ordercommission.order;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderGroupResponse(
        Long id,
        Long customerId,
        String customerName,
        LocalDate orderDate,
        String assignee,
        String salesGroup,
        int lineCount,
        BigDecimal totalSalesAmount,
        String summaryStatus
) {
}
