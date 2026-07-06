package com.jieyue.ordercommission.order;

import java.math.BigDecimal;

public record OrderLineUpdateRequest(
        String assignee,
        Long supplierId,
        BigDecimal costPrice,
        String unit,
        String remarks
) {
}
