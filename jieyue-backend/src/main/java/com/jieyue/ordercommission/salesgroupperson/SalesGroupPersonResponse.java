package com.jieyue.ordercommission.salesgroupperson;

import java.math.BigDecimal;

public record SalesGroupPersonResponse(
        Long id,
        String salesGroup,
        String personName,
        String phone,
        BigDecimal salary,
        BigDecimal rent,
        BigDecimal taxAmount,
        BigDecimal otherExpense
) {
    public static SalesGroupPersonResponse from(SalesGroupPerson person) {
        return new SalesGroupPersonResponse(
                person.getId(),
                person.getSalesGroup(),
                person.getPersonName(),
                person.getPhone(),
                person.getSalary(),
                person.getRent(),
                person.getTaxAmount(),
                person.getOtherExpense()
        );
    }
}
