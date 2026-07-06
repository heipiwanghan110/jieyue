package com.jieyue.ordercommission.dashboard;

import java.math.BigDecimal;

public record DashboardMetrics(
        int orderedCount,
        int arrivedCount,
        int shippedCount,
        BigDecimal monthlyCommission
) {
}
