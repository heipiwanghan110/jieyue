package com.jieyue.ordercommission.dashboard;

import java.math.BigDecimal;

public record SalesGroupDashboardRow(
        String salesGroup,
        BigDecimal annualRevenue,
        BigDecimal monthlyRevenue,
        BigDecimal annualOrderAmount,
        BigDecimal monthlyOrderAmount,
        BigDecimal totalOrderQuantity,
        BigDecimal monthlyOrderQuantity,
        long pendingOrderCount,
        BigDecimal monthlyInvoicedPurchaseCost,
        BigDecimal difference,
        BigDecimal salaryExpense,
        BigDecimal entertainmentExpense,
        BigDecimal businessExpense,
        BigDecimal rentExpense,
        BigDecimal otherExpense,
        BigDecimal taxExpense,
        BigDecimal netProfit
) {
}
