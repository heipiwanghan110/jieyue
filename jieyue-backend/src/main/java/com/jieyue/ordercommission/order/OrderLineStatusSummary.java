package com.jieyue.ordercommission.order;

public record OrderLineStatusSummary(
        long ordered,
        long arrived,
        long shipped
) {
}
