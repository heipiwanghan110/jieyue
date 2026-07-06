package com.jieyue.ordercommission.sku;

import java.math.BigDecimal;

public record SkuCommissionRateResponse(
        String beneficiary,
        BigDecimal rate,
        int sortOrder
) {
    public static SkuCommissionRateResponse from(SkuCommissionRate rate) {
        return new SkuCommissionRateResponse(rate.getBeneficiary(), rate.getRate(), rate.getSortOrder());
    }
}
