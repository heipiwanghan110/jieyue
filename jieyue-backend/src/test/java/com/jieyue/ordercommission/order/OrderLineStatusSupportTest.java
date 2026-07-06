package com.jieyue.ordercommission.order;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderLineStatusSupportTest {

    @Test
    void treatsNullStatusAsActive() {
        assertTrue(OrderLineStatusSupport.isActive((OrderLineStatus) null));
    }

    @Test
    void treatsCustomerCancelledAsInactive() {
        assertFalse(OrderLineStatusSupport.isActive(OrderLineStatus.CUSTOMER_CANCELLED));
    }

    @Test
    void treatsOtherStatusesAsActive() {
        assertTrue(OrderLineStatusSupport.isActive(OrderLineStatus.ORDERED));
        assertTrue(OrderLineStatusSupport.isActive(OrderLineStatus.SHIPPED));
    }
}
