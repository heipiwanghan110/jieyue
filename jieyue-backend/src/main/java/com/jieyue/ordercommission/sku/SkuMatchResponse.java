package com.jieyue.ordercommission.sku;

public record SkuMatchResponse(
        boolean matched,
        SkuResponse sku,
        String reason
) {
    public static SkuMatchResponse success(SkuResponse sku) {
        return new SkuMatchResponse(true, sku, null);
    }

    public static SkuMatchResponse failure(String reason) {
        return new SkuMatchResponse(false, null, reason);
    }
}
