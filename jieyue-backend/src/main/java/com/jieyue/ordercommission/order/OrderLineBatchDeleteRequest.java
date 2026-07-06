package com.jieyue.ordercommission.order;

import java.util.List;

public record OrderLineBatchDeleteRequest(
        List<Long> ids
) {
}
