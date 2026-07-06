package com.jieyue.ordercommission.dashboard;

public record RecentOrderLine(
        String customer,
        String poNo,
        String productId,
        String assignee,
        String status
) {
}
