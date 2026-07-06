package com.jieyue.ordercommission.supplier;

import java.util.List;

public record SupplierBatchDeleteRequest(
        List<Long> ids
) {
}
