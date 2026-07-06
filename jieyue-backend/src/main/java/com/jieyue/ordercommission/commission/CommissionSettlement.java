package com.jieyue.ordercommission.commission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "commission_settlements")
public class CommissionSettlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 7)
    private String settlementMonth;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal totalInvoicedAmount;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal totalCommission;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal totalRebate;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(length = 2048)
    private String ruleSnapshot;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected CommissionSettlement() {
    }

    public CommissionSettlement(
            String settlementMonth,
            BigDecimal totalInvoicedAmount,
            BigDecimal totalCommission,
            BigDecimal totalRebate,
            String status,
            String ruleSnapshot,
            LocalDateTime createdAt
    ) {
        this.settlementMonth = settlementMonth;
        this.totalInvoicedAmount = totalInvoicedAmount;
        this.totalCommission = totalCommission;
        this.totalRebate = totalRebate;
        this.status = status;
        this.ruleSnapshot = ruleSnapshot;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getSettlementMonth() {
        return settlementMonth;
    }

    public BigDecimal getTotalInvoicedAmount() {
        return totalInvoicedAmount;
    }

    public BigDecimal getTotalCommission() {
        return totalCommission;
    }

    public BigDecimal getTotalRebate() {
        return totalRebate;
    }

    public String getStatus() {
        return status;
    }

    public String getRuleSnapshot() {
        return ruleSnapshot;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void updateTotalCommission(BigDecimal totalCommission) {
        this.totalCommission = totalCommission;
    }
}
