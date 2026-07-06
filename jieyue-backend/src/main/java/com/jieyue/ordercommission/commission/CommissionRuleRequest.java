package com.jieyue.ordercommission.commission;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CommissionRuleRequest(
        String name,
        String beneficiary1,
        String beneficiary2,
        String beneficiary3,
        String beneficiary4,
        String beneficiary5,
        BigDecimal rate1,
        BigDecimal rate2,
        BigDecimal rate3,
        BigDecimal rate4,
        BigDecimal rate5,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        int version,
        String scope
) {
}
