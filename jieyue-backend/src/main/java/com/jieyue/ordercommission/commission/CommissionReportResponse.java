package com.jieyue.ordercommission.commission;

import java.math.BigDecimal;
import java.util.List;

public record CommissionReportResponse(
        String orderMonth,
        String orderMonthFrom,
        String orderMonthTo,
        BigDecimal totalInvoicedAmount,
        BigDecimal totalCommission,
        List<CommissionReportRowResponse> details
) {
}
