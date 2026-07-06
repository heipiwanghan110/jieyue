package com.jieyue.ordercommission.commission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "commission_details")
public class CommissionDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long settlementId;

    @Column(nullable = false)
    private Long orderLineId;

    @Column(length = 64)
    private String assignee;

    @Column(length = 64)
    private String salesGroup;

    @Column(length = 128)
    private String customerName;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal invoicedAmount;

    @Column(nullable = false)
    private int orderCount;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal orderAmount;

    @Column(precision = 8, scale = 4)
    private BigDecimal commissionRate;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal baseCommissionAmount;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal commissionAmount;

    @Column(length = 64)
    private String beneficiary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CommissionDetailStatus status;

    protected CommissionDetail() {
    }

    public CommissionDetail(
            Long settlementId,
            Long orderLineId,
            String assignee,
            String salesGroup,
            String customerName,
            BigDecimal invoicedAmount,
            int orderCount,
            BigDecimal orderAmount,
            BigDecimal commissionRate,
            BigDecimal baseCommissionAmount,
            BigDecimal commissionAmount,
            String beneficiary,
            CommissionDetailStatus status
    ) {
        this.settlementId = settlementId;
        this.orderLineId = orderLineId;
        this.assignee = assignee;
        this.salesGroup = salesGroup;
        this.customerName = customerName;
        this.invoicedAmount = invoicedAmount;
        this.orderCount = orderCount;
        this.orderAmount = orderAmount;
        this.commissionRate = commissionRate;
        this.baseCommissionAmount = baseCommissionAmount;
        this.commissionAmount = commissionAmount;
        this.beneficiary = beneficiary;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public Long getSettlementId() {
        return settlementId;
    }

    public Long getOrderLineId() {
        return orderLineId;
    }

    public String getAssignee() {
        return assignee;
    }

    public String getSalesGroup() {
        return salesGroup;
    }

    public String getCustomerName() {
        return customerName;
    }

    public BigDecimal getInvoicedAmount() {
        return invoicedAmount;
    }

    public int getOrderCount() {
        return orderCount;
    }

    public BigDecimal getOrderAmount() {
        return orderAmount;
    }

    public BigDecimal getCommissionRate() {
        return commissionRate;
    }

    public BigDecimal getBaseCommissionAmount() {
        return baseCommissionAmount;
    }

    public BigDecimal getCommissionAmount() {
        return commissionAmount;
    }

    public String getBeneficiary() {
        return beneficiary;
    }

    public CommissionDetailStatus getStatus() {
        return status;
    }

    public void updateCommission(BigDecimal commissionRate, BigDecimal commissionAmount) {
        this.commissionRate = commissionRate;
        this.commissionAmount = commissionAmount;
    }

    public void markSettled() {
        this.status = CommissionDetailStatus.SETTLED;
    }
}
