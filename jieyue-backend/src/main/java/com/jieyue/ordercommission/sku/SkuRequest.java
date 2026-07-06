package com.jieyue.ordercommission.sku;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record SkuRequest(
        String customerPartNo,
        String productId,
        String customerDescription,
        @NotBlank String productName,
        String model,
        String brand,
        String unit,
        List<SkuCommissionRateResponse> commissionRates
) {
}
