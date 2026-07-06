package com.jieyue.ordercommission.salesgroupperson;

import java.math.BigDecimal;

public interface SalesGroupPersonExpenseAggregate {

    String getSalesGroup();

    BigDecimal getSalaryTotal();

    BigDecimal getRentTotal();

    BigDecimal getOtherExpenseTotal();

    BigDecimal getTaxAmountTotal();
}
