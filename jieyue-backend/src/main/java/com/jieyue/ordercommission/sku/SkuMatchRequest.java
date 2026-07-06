package com.jieyue.ordercommission.sku;


public record SkuMatchRequest(
        String productId,
        String customerPartNo
) {
}
