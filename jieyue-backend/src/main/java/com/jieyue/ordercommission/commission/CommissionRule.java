package com.jieyue.ordercommission.commission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "commission_rules")
public class CommissionRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 64)
    private String beneficiary1;

    @Column(length = 64)
    private String beneficiary2;

    @Column(length = 64)
    private String beneficiary3;

    @Column(length = 64)
    private String beneficiary4;

    @Column(length = 64)
    private String beneficiary5;

    @Column(precision = 8, scale = 4)
    private BigDecimal rate1;

    @Column(precision = 8, scale = 4)
    private BigDecimal rate2;

    @Column(precision = 8, scale = 4)
    private BigDecimal rate3;

    @Column(precision = 8, scale = 4)
    private BigDecimal rate4;

    @Column(precision = 8, scale = 4)
    private BigDecimal rate5;

    @Column(nullable = false)
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @Column(nullable = false)
    private int version;

    @Column(length = 128)
    private String scope;

    protected CommissionRule() {
    }

    public CommissionRule(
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
        this.name = name;
        this.beneficiary1 = beneficiary1;
        this.beneficiary2 = beneficiary2;
        this.beneficiary3 = beneficiary3;
        this.beneficiary4 = beneficiary4;
        this.beneficiary5 = beneficiary5;
        this.rate1 = rate1;
        this.rate2 = rate2;
        this.rate3 = rate3;
        this.rate4 = rate4;
        this.rate5 = rate5;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.version = version;
        this.scope = scope;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBeneficiary1() {
        return beneficiary1;
    }

    public String getBeneficiary2() {
        return beneficiary2;
    }

    public String getBeneficiary3() {
        return beneficiary3;
    }

    public String getBeneficiary4() {
        return beneficiary4;
    }

    public String getBeneficiary5() {
        return beneficiary5;
    }

    public BigDecimal getRate1() {
        return rate1;
    }

    public BigDecimal getRate2() {
        return rate2;
    }

    public BigDecimal getRate3() {
        return rate3;
    }

    public BigDecimal getRate4() {
        return rate4;
    }

    public BigDecimal getRate5() {
        return rate5;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public LocalDate getEffectiveTo() {
        return effectiveTo;
    }

    public int getVersion() {
        return version;
    }

    public String getScope() {
        return scope;
    }
}
