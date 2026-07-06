package com.jieyue.ordercommission.order;

public record OrderStatusUpdateRequest(
        OrderLineStatus status
) {
}
