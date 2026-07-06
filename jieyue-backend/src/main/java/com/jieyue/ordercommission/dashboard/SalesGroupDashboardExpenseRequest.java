package com.jieyue.ordercommission.dashboard;

import java.math.BigDecimal;

public record SalesGroupDashboardExpenseRequest(
        BigDecimal salaryExpense,
        BigDecimal entertainmentExpense,
        BigDecimal businessExpense,
        BigDecimal rentExpense,
        BigDecimal otherExpense,
        BigDecimal taxExpense
) {
}
