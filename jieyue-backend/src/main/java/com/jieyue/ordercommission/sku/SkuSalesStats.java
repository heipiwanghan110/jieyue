package com.jieyue.ordercommission.sku;

import java.math.BigDecimal;

public record SkuSalesStats(int salesCount, BigDecimal salesUntaxedTotal) {

    public static SkuSalesStats empty() {
        return new SkuSalesStats(0, null);
    }
}
