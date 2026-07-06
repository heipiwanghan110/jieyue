package com.jieyue.ordercommission.pricing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PricingServiceTest {

    private final PricingService pricingService = new PricingService();

    @Test
    void calculatesSalesCostAndGrossProfit() {
        PricingService.AmountResult result = pricingService.calculate(
                new BigDecimal("10"),
                new BigDecimal("145.00"),
                new BigDecimal("120.00")
        );
        assertEquals(0, new BigDecimal("1450.0000").compareTo(result.salesAmount()));
        assertEquals(0, new BigDecimal("1200.0000").compareTo(result.costAmount()));
        assertEquals(0, new BigDecimal("250.0000").compareTo(result.grossProfit()));
        assertEquals(0, new BigDecimal("163.8500").compareTo(result.salesPriceInTax()));
        assertEquals(0, new BigDecimal("1638.5000").compareTo(result.salesAmountInTax()));
        assertEquals(0, new BigDecimal("135.6000").compareTo(result.costPriceInTax()));
        assertEquals(0, new BigDecimal("1356.0000").compareTo(result.costAmountInTax()));
        assertEquals(0, new BigDecimal("282.5000").compareTo(result.grossProfitInTax()));
    }

    @Test
    void appliesDefaultTaxRate() {
        BigDecimal taxInclusive = pricingService.taxInclusiveAmount(new BigDecimal("100"), null);
        assertEquals(0, new BigDecimal("113.0000").compareTo(taxInclusive));
    }

    @Test
    void appliesCustomTaxRate() {
        BigDecimal taxInclusive = pricingService.taxInclusiveAmount(new BigDecimal("100"), new BigDecimal("0.06"));
        assertEquals(0, new BigDecimal("106.0000").compareTo(taxInclusive));
    }

    @Test
    void leavesDerivedFieldsEmptyWhenUnitPriceMissing() {
        PricingService.AmountResult salesOnly = pricingService.calculate(
                new BigDecimal("5"),
                new BigDecimal("145.00"),
                null
        );
        assertEquals(0, new BigDecimal("725.0000").compareTo(salesOnly.salesAmount()));
        assertNull(salesOnly.costAmount());
        assertNull(salesOnly.grossProfit());
        assertNull(salesOnly.costPriceInTax());
        assertNull(salesOnly.costAmountInTax());
        assertNull(salesOnly.grossProfitInTax());

        PricingService.AmountResult costOnly = pricingService.calculate(
                new BigDecimal("5"),
                null,
                new BigDecimal("120.00")
        );
        assertNull(costOnly.salesAmount());
        assertEquals(0, new BigDecimal("600.0000").compareTo(costOnly.costAmount()));
        assertNull(costOnly.grossProfit());
        assertNull(costOnly.salesPriceInTax());
        assertNull(costOnly.salesAmountInTax());

        PricingService.AmountResult quantityOnly = pricingService.calculate(
                new BigDecimal("5"),
                null,
                null
        );
        assertNull(quantityOnly.salesAmount());
        assertNull(quantityOnly.costAmount());
        assertNull(quantityOnly.grossProfit());
    }

    @Test
    void taxInclusiveAmountReturnsNullForNullInput() {
        assertNull(pricingService.taxInclusiveAmount(null, null));
    }
}
