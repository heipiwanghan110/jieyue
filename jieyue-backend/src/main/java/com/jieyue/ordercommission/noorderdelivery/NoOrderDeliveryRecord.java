package com.jieyue.ordercommission.noorderdelivery;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "no_order_delivery_records")
public class NoOrderDeliveryRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate deliveryDate;

    @Column(nullable = false, length = 64)
    private String salesGroup;

    private Long customerId;

    @Column(length = 128)
    private String customerOrderDept;

    @Column(length = 64)
    private String customerOrderContact;

    @Column(length = 64)
    private String customerPurchaser;

    @Column(length = 64)
    private String customerPartNo;

    @Column(length = 64)
    private String productId;

    @Column(length = 512)
    private String customerDescription;

    @Column(nullable = false, length = 128)
    private String productName;

    @Column(length = 256)
    private String model;

    @Column(length = 64)
    private String brand;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(length = 32)
    private String unit;

    @Column(precision = 18, scale = 4)
    private BigDecimal salesPrice;

    @Column(precision = 18, scale = 4)
    private BigDecimal salesAmount;

    @Column(length = 64)
    private String assignee;

    @Column(length = 64)
    private String status;

    @Column(precision = 18, scale = 4)
    private BigDecimal costPrice;

    @Column(precision = 18, scale = 4)
    private BigDecimal costAmount;

    @Column(length = 256)
    private String attachmentNote;

    private Long supplierId;

    @Column(length = 64)
    private String supplierContact;

    @Column(length = 128)
    private String supplierContactInfo;

    @Column(length = 512)
    private String remarks;

    @Column(nullable = false, length = 64)
    private String createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected NoOrderDeliveryRecord() {
    }

    public NoOrderDeliveryRecord(NoOrderDeliveryRequest request, String createdBy) {
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
        apply(request);
    }

    public void apply(NoOrderDeliveryRequest request) {
        this.deliveryDate = request.deliveryDate();
        this.salesGroup = text(request.salesGroup());
        this.customerId = request.customerId();
        this.customerOrderDept = text(request.customerOrderDept());
        this.customerOrderContact = text(request.customerOrderContact());
        this.customerPurchaser = text(request.customerPurchaser());
        this.customerPartNo = text(request.customerPartNo());
        this.productId = text(request.productId());
        this.customerDescription = text(request.customerDescription());
        this.productName = text(request.productName());
        this.model = text(request.model());
        this.brand = text(request.brand());
        this.quantity = request.quantity();
        this.unit = text(request.unit());
        this.salesPrice = request.salesPrice();
        this.salesAmount = multiply(request.quantity(), request.salesPrice());
        this.assignee = text(request.assignee());
        this.status = text(request.status());
        this.costPrice = request.costPrice();
        this.costAmount = multiply(request.quantity(), request.costPrice());
        this.attachmentNote = text(request.attachmentNote());
        this.supplierId = request.supplierId();
        this.supplierContact = text(request.supplierContact());
        this.supplierContactInfo = text(request.supplierContactInfo());
        this.remarks = text(request.remarks());
        this.updatedAt = LocalDateTime.now();
    }

    private BigDecimal multiply(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return null;
        }
        return left.multiply(right);
    }

    private String text(String value) {
        return value == null ? "" : value.trim();
    }

    public Long getId() { return id; }
    public LocalDate getDeliveryDate() { return deliveryDate; }
    public String getSalesGroup() { return salesGroup; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerOrderDept() { return customerOrderDept; }
    public String getCustomerOrderContact() { return customerOrderContact; }
    public String getCustomerPurchaser() { return customerPurchaser; }
    public String getCustomerPartNo() { return customerPartNo; }
    public String getProductId() { return productId; }
    public String getCustomerDescription() { return customerDescription; }
    public String getProductName() { return productName; }
    public String getModel() { return model; }
    public String getBrand() { return brand; }
    public BigDecimal getQuantity() { return quantity; }
    public String getUnit() { return unit; }
    public BigDecimal getSalesPrice() { return salesPrice; }
    public BigDecimal getSalesAmount() { return salesAmount; }
    public String getAssignee() { return assignee; }
    public String getStatus() { return status; }
    public BigDecimal getCostPrice() { return costPrice; }
    public BigDecimal getCostAmount() { return costAmount; }
    public String getAttachmentNote() { return attachmentNote; }
    public Long getSupplierId() { return supplierId; }
    public String getSupplierContact() { return supplierContact; }
    public String getSupplierContactInfo() { return supplierContactInfo; }
    public String getRemarks() { return remarks; }
    public String getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
