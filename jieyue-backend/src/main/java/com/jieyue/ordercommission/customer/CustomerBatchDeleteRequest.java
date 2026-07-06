package com.jieyue.ordercommission.customer;

import java.util.List;

public record CustomerBatchDeleteRequest(
        List<Long> ids
) {
}
