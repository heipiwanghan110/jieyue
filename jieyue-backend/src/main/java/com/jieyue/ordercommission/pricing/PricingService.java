package com.jieyue.ordercommission.pricing;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PricingService {

    public static final BigDecimal DEFAULT_TAX_RATE = new BigDecimal("0.13");

    public AmountResult calculate(BigDecimal quantity, BigDecimal salesPrice, BigDecimal costPrice) {
        return calculate(quantity, salesPrice, costPrice, DEFAULT_TAX_RATE);
    }

    public AmountResult calculate(
            BigDecimal quantity,
            BigDecimal salesPrice,
            BigDecimal costPrice,
            BigDecimal taxRate
    ) {
        BigDecimal rate = taxRate == null ? DEFAULT_TAX_RATE : taxRate;

        BigDecimal salesAmount = null;
        BigDecimal salesPriceInTax = null;
        BigDecimal salesAmountInTax = null;
        if (salesPrice != null && quantity != null) {
            salesAmount = quantity.multiply(salesPrice).setScale(4, RoundingMode.HALF_UP);
            salesPriceInTax = taxInclusiveAmount(salesPrice, rate);
            salesAmountInTax = taxInclusiveAmount(salesAmount, rate);
        }

        BigDecimal costAmount = null;
        BigDecimal costPriceInTax = null;
        BigDecimal costAmountInTax = null;
        if (costPrice != null && quantity != null) {
            costAmount = quantity.multiply(costPrice).setScale(4, RoundingMode.HALF_UP);
            costPriceInTax = taxInclusiveAmount(costPrice, rate);
            costAmountInTax = taxInclusiveAmount(costAmount, rate);
        }

        BigDecimal grossProfit = null;
        BigDecimal grossProfitInTax = null;
        if (salesAmount != null && costAmount != null) {
            grossProfit = salesAmount.subtract(costAmount).setScale(4, RoundingMode.HALF_UP);
            grossProfitInTax = salesAmountInTax.subtract(costAmountInTax).setScale(4, RoundingMode.HALF_UP);
        }

        return new AmountResult(
                salesAmount,
                costAmount,
                grossProfit,
                salesPriceInTax,
                costPriceInTax,
                salesAmountInTax,
                costAmountInTax,
                grossProfitInTax
        );
    }

    public BigDecimal taxInclusiveUnitPrice(BigDecimal unitPrice, BigDecimal taxRate) {
        return taxInclusiveAmount(unitPrice, taxRate);
    }

    public BigDecimal taxInclusiveAmount(BigDecimal amount, BigDecimal taxRate) {
        if (amount == null) {
            return null;
        }
        BigDecimal rate = taxRate == null ? DEFAULT_TAX_RATE : taxRate;
        return amount.multiply(BigDecimal.ONE.add(rate)).setScale(4, RoundingMode.HALF_UP);
    }

    public record AmountResult(
            BigDecimal salesAmount,
            BigDecimal costAmount,
            BigDecimal grossProfit,
            BigDecimal salesPriceInTax,
            BigDecimal costPriceInTax,
            BigDecimal salesAmountInTax,
            BigDecimal costAmountInTax,
            BigDecimal grossProfitInTax
    ) {
    }
}
