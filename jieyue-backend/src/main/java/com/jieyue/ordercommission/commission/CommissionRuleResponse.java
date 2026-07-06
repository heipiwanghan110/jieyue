package com.jieyue.ordercommission.commission;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CommissionRuleResponse(
        Long id,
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
    public static CommissionRuleResponse from(CommissionRule rule) {
        return new CommissionRuleResponse(
                rule.getId(),
                rule.getName(),
                rule.getBeneficiary1(),
                rule.getBeneficiary2(),
                rule.getBeneficiary3(),
                rule.getBeneficiary4(),
                rule.getBeneficiary5(),
                rule.getRate1(),
                rule.getRate2(),
                rule.getRate3(),
                rule.getRate4(),
                rule.getRate5(),
                rule.getEffectiveFrom(),
                rule.getEffectiveTo(),
                rule.getVersion(),
                rule.getScope()
        );
    }
}
