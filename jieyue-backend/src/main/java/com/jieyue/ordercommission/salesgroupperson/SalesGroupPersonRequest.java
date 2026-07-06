package com.jieyue.ordercommission.salesgroupperson;

import java.math.BigDecimal;

public record SalesGroupPersonRequest(
        String salesGroup,
        String personName,
        String phone,
        BigDecimal salary,
        BigDecimal rent,
        BigDecimal taxAmount,
        BigDecimal otherExpense
) {
}
