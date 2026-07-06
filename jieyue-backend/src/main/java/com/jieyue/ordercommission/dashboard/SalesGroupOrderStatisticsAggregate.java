package com.jieyue.ordercommission.dashboard;

import java.math.BigDecimal;

public interface SalesGroupOrderStatisticsAggregate {

    String getSalesGroup();

    BigDecimal getAnnualOrderAmount();

    BigDecimal getMonthlyOrderAmount();

    BigDecimal getTotalOrderQuantity();

    BigDecimal getMonthlyOrderQuantity();

    Long getPendingOrderCount();

    BigDecimal getMonthlyInvoicedPurchaseCost();
}
