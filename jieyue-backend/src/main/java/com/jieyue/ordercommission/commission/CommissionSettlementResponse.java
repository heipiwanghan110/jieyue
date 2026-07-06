package com.jieyue.ordercommission.commission;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CommissionSettlementResponse(
        Long id,
        String settlementMonth,
        BigDecimal totalInvoicedAmount,
        BigDecimal totalCommission,
        BigDecimal totalRebate,
        String status,
        String ruleSnapshot,
        LocalDateTime createdAt
) {
    public static CommissionSettlementResponse from(CommissionSettlement settlement) {
        return new CommissionSettlementResponse(
                settlement.getId(),
                settlement.getSettlementMonth(),
                settlement.getTotalInvoicedAmount(),
                settlement.getTotalCommission(),
                settlement.getTotalRebate(),
                settlement.getStatus(),
                settlement.getRuleSnapshot(),
                settlement.getCreatedAt()
        );
    }
}
