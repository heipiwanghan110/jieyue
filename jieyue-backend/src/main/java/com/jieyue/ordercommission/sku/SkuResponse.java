package com.jieyue.ordercommission.sku;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SkuResponse(
        Long id,
        String customerPartNo,
        String productId,
        String customerDescription,
        String productName,
        String model,
        String brand,
        String unit,
        String commissionPersonnel,
        Integer salesCount,
        BigDecimal salesUntaxedTotal,
        LocalDateTime operationTime,
        List<SkuCommissionRateResponse> commissionRates
) {
    public static SkuResponse from(
            Sku sku,
            List<SkuCommissionRate> commissionRates
    ) {
        return from(sku, commissionRates, sku.getSalesCount(), sku.getSalesUntaxedTotal());
    }

    public static SkuResponse from(
            Sku sku,
            List<SkuCommissionRate> commissionRates,
            Integer salesCount,
            BigDecimal salesUntaxedTotal
    ) {
        return new SkuResponse(
                sku.getId(),
                sku.getCustomerPartNo(),
                sku.getProductId(),
                sku.getCustomerDescription(),
                sku.getProductName(),
                sku.getModel(),
                sku.getBrand(),
                sku.getUnit(),
                sku.getCommissionPersonnel(),
                salesCount,
                salesUntaxedTotal,
                sku.getUpdatedAt(),
                commissionRates.stream().map(SkuCommissionRateResponse::from).toList()
        );
    }
}
