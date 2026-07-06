package com.jieyue.ordercommission.order;

import java.util.List;

public record PagedOrderLineResponse(
        List<OrderLineResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        OrderLineStatusSummary statusSummary
) {
}
