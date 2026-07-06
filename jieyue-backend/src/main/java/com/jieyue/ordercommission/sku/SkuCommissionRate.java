package com.jieyue.ordercommission.sku;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "sku_commission_rates")
public class SkuCommissionRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long skuId;

    @Column(nullable = false, length = 64)
    private String beneficiary;

    @Column(nullable = false, precision = 8, scale = 4)
    private BigDecimal rate;

    @Column(nullable = false)
    private int sortOrder;

    protected SkuCommissionRate() {
    }

    public SkuCommissionRate(Long skuId, String beneficiary, BigDecimal rate, int sortOrder) {
        this.skuId = skuId;
        this.beneficiary = beneficiary;
        this.rate = rate;
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public Long getSkuId() {
        return skuId;
    }

    public String getBeneficiary() {
        return beneficiary;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
