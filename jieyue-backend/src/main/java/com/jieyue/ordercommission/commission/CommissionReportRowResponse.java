package com.jieyue.ordercommission.commission;

import java.math.BigDecimal;

public record CommissionReportRowResponse(
        String assignee,
        String salesGroup,
        int orderCount,
        BigDecimal orderAmount,
        BigDecimal invoicedAmount,
        BigDecimal commissionAmount
) {
}
