package com.jieyue.ordercommission.order;

public final class OrderLineStatusSupport {

    private OrderLineStatusSupport() {
    }

    public static boolean isActive(OrderLine line) {
        return line != null && isActive(line.getStatus());
    }

    public static boolean isActive(OrderLineStatus status) {
        return status == null || status != OrderLineStatus.CUSTOMER_CANCELLED;
    }
}
