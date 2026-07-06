package com.jieyue.ordercommission.sku;

import java.util.List;

public record SkuBatchDeleteRequest(
        List<Long> ids
) {
}
