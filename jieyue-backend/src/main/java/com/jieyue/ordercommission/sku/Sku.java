package com.jieyue.ordercommission.sku;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "skus")
public class Sku {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 64)
    private String customerPartNo;

    @Column(length = 64)
    private String productId;

    @Column(length = 256)
    private String customerDescription;

    @Column(nullable = false, length = 128)
    private String productName;

    @Column(length = 256)
    private String model;

    @Column(length = 64)
    private String brand;

    @Column(length = 32)
    private String unit;

    @Column(length = 128)
    private String commissionPersonnel;

    @Column(nullable = false)
    private Integer salesCount;

    @Column(precision = 18, scale = 4)
    private BigDecimal salesUntaxedTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SkuStatus status;

    @Column
    private LocalDateTime updatedAt;

    protected Sku() {
    }

    public Sku(
            String customerPartNo,
            String productId,
            String customerDescription,
            String productName,
            String model,
            String brand,
            String unit,
            String commissionPersonnel,
            Integer salesCount,
            BigDecimal salesUntaxedTotal,
            SkuStatus status
    ) {
        this.customerPartNo = customerPartNo;
        this.productId = productId;
        this.customerDescription = customerDescription;
        this.productName = productName;
        this.model = model;
        this.brand = brand;
        this.unit = unit;
        this.commissionPersonnel = commissionPersonnel;
        this.salesCount = salesCount == null ? 0 : Math.max(0, salesCount);
        this.salesUntaxedTotal = salesUntaxedTotal;
        this.status = status;
        touchOperationTime();
    }

    public void update(
            String customerPartNo,
            String productId,
            String customerDescription,
            String productName,
            String model,
            String brand,
            String unit,
            String commissionPersonnel,
            Integer salesCount,
            BigDecimal salesUntaxedTotal
    ) {
        this.customerPartNo = customerPartNo;
        this.productId = productId;
        this.customerDescription = customerDescription;
        this.productName = productName;
        this.model = model;
        this.brand = brand;
        this.unit = unit;
        this.commissionPersonnel = commissionPersonnel;
        this.salesCount = salesCount == null ? 0 : Math.max(0, salesCount);
        this.salesUntaxedTotal = salesUntaxedTotal;
        touchOperationTime();
    }

    public void updateStatus(SkuStatus status) {
        this.status = status;
        touchOperationTime();
    }

    public void touchOperationTime() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getCustomerPartNo() {
        return customerPartNo;
    }

    public String getProductId() {
        return productId;
    }

    public String getCustomerDescription() {
        return customerDescription;
    }

    public String getProductName() {
        return productName;
    }

    public String getModel() {
        return model;
    }

    public String getBrand() {
        return brand;
    }

    public String getUnit() {
        return unit;
    }

    public String getCommissionPersonnel() {
        return commissionPersonnel;
    }

    public Integer getSalesCount() {
        return salesCount;
    }

    public BigDecimal getSalesUntaxedTotal() {
        return salesUntaxedTotal;
    }

    public SkuStatus getStatus() {
        return status;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
