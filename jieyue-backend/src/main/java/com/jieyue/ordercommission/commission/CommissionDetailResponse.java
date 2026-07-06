package com.jieyue.ordercommission.commission;

import java.math.BigDecimal;

public record CommissionDetailResponse(
        Long id,
        Long settlementId,
        Long orderLineId,
        String assignee,
        String salesGroup,
        int orderCount,
        BigDecimal orderAmount,
        BigDecimal invoicedAmount,
        BigDecimal commissionRate,
        BigDecimal baseCommissionAmount,
        BigDecimal commissionAmount,
        String status,
        String statusLabel
) {
    public static CommissionDetailResponse from(CommissionDetail detail) {
        return new CommissionDetailResponse(
                detail.getId(),
                detail.getSettlementId(),
                detail.getOrderLineId(),
                detail.getAssignee(),
                detail.getSalesGroup(),
                detail.getOrderCount(),
                detail.getOrderAmount(),
                detail.getInvoicedAmount(),
                detail.getCommissionRate(),
                detail.getBaseCommissionAmount(),
                detail.getCommissionAmount(),
                detail.getStatus().name(),
                detail.getStatus().getLabel()
        );
    }
}
