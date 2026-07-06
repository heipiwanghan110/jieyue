package com.jieyue.ordercommission.invoiceinfo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "invoice_infos")
public class InvoiceInfo {

    private static final ZoneId BEIJING_ZONE = ZoneId.of("Asia/Shanghai");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime recordDate;

    @Column(length = 64)
    private String orderNo;

    @Column(name = "customer_item_code", length = 64)
    private String productId;

    @Column(name = "name", nullable = false, length = 256)
    private String productName;

    @Column(length = 64)
    private String brand;

    @Column(length = 256)
    private String model;

    @Column(precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(length = 32)
    private String unit;

    @Column(name = "unit_price", precision = 18, scale = 4)
    private BigDecimal salesPrice;

    @Column(name = "tax_inclusive_unit_price", precision = 18, scale = 4)
    private BigDecimal salesPriceTaxInclusive;

    @Column(name = "tax_exclusive_line_amount", precision = 18, scale = 4)
    private BigDecimal salesAmount;

    @Column(name = "tax_inclusive_line_amount", precision = 18, scale = 4)
    private BigDecimal salesAmountTaxInclusive;

    @Column(precision = 18, scale = 6)
    private BigDecimal taxRate;

    private LocalDate invoiceDate;

    @Column(nullable = false)
    private boolean customerCancelled;

    @Column(nullable = false, length = 64)
    private String createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected InvoiceInfo() {
    }

    public InvoiceInfo(InvoiceInfoRequest request, String createdBy) {
        this.createdBy = createdBy;
        this.createdAt = nowInBeijing();
        this.updatedAt = this.createdAt;
        applyOnCreate(request);
    }

    public void applyOnCreate(InvoiceInfoRequest request) {
        this.recordDate = nowInBeijing();
        applyFields(request);
        this.updatedAt = this.recordDate;
    }

    public void applyOnUpdate(InvoiceInfoRequest request) {
        applyFields(request);
        this.updatedAt = nowInBeijing();
    }

    public void markCustomerCancelled() {
        this.customerCancelled = true;
        this.updatedAt = nowInBeijing();
    }

    private static LocalDateTime nowInBeijing() {
        return LocalDateTime.now(BEIJING_ZONE).withNano(0);
    }

    private void applyFields(InvoiceInfoRequest request) {
        this.orderNo = text(request.orderNo());
        this.productId = text(request.productId());
        this.productName = text(request.productName());
        this.brand = text(request.brand());
        this.model = text(request.model());
        this.quantity = request.quantity();
        this.unit = text(request.unit());
        this.salesPrice = request.salesPrice();
        applySalesDerivedAmounts();
        this.taxRate = InvoiceInfoTaxRate.FIXED;
        this.invoiceDate = request.invoiceDate();
    }

    private void applySalesDerivedAmounts() {
        this.salesPriceTaxInclusive = taxInclusiveAmount(this.salesPrice);
        this.salesAmount = lineAmount(this.salesPrice, this.quantity);
        this.salesAmountTaxInclusive = taxInclusiveAmount(this.salesAmount);
    }

    private BigDecimal taxInclusiveAmount(BigDecimal untaxedAmount) {
        if (untaxedAmount == null) {
            return null;
        }
        return untaxedAmount.multiply(InvoiceInfoTaxRate.FIXED).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal lineAmount(BigDecimal unitPrice, BigDecimal quantity) {
        if (unitPrice == null || quantity == null) {
            return null;
        }
        return unitPrice.multiply(quantity).setScale(4, RoundingMode.HALF_UP);
    }

    private String text(String value) {
        return value == null ? "" : value.trim();
    }

    public Long getId() { return id; }
    public LocalDateTime getRecordDate() { return recordDate; }
    public String getOrderNo() { return orderNo; }
    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public BigDecimal getQuantity() { return quantity; }
    public String getUnit() { return unit; }
    public BigDecimal getSalesPrice() { return salesPrice; }
    public BigDecimal getSalesPriceTaxInclusive() { return salesPriceTaxInclusive; }
    public BigDecimal getSalesAmount() { return salesAmount; }
    public BigDecimal getSalesAmountTaxInclusive() { return salesAmountTaxInclusive; }
    public BigDecimal getTaxRate() { return taxRate; }
    public LocalDate getInvoiceDate() { return invoiceDate; }
    public boolean isCustomerCancelled() { return customerCancelled; }
    public String getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
