package com.jieyue.ordercommission.invoiceinfo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record InvoiceInfoRequest(
        LocalDateTime recordDate,
        String orderNo,
        String productId,
        String productName,
        String brand,
        String model,
        BigDecimal quantity,
        String unit,
        BigDecimal salesPrice,
        BigDecimal salesPriceTaxInclusive,
        BigDecimal salesAmount,
        BigDecimal salesAmountTaxInclusive,
        BigDecimal taxRate,
        LocalDate invoiceDate
) {
}
