package com.jieyue.ordercommission.sku;

import java.math.BigDecimal;

public interface SkuOrderSalesAggregate {

    String getCustomerPartNo();

    String getProductId();

    Long getSalesCount();

    BigDecimal getSalesUntaxedTotal();
}
