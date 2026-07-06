package com.jieyue.ordercommission.dashboard;

import java.util.List;

public record DashboardSummary(
        String selectedMonth,
        String selectedMonthFrom,
        String selectedMonthTo,
        DashboardMetrics metrics,
        List<RecentOrderLine> recentOrderLines,
        List<SalesGroupDashboardRow> salesGroupStatistics
) {
}
