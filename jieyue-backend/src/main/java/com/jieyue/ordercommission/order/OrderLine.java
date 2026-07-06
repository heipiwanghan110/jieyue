package com.jieyue.ordercommission.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderGroupId;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private LocalDate orderDate;

    @Column(length = 64)
    private String poNo1;

    @Column(length = 64)
    private String poNo2;

    @Column(length = 64)
    private String poNo3;

    @Column(length = 64)
    private String customerPartNo;

    @Column(length = 64)
    private String productId;

    @Column(length = 64)
    private String skuCode;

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
    private BigDecimal costPrice;

    @Column(precision = 18, scale = 4)
    private BigDecimal salesAmount;

    @Column(precision = 18, scale = 4)
    private BigDecimal costAmount;

    @Column(precision = 18, scale = 4)
    private BigDecimal grossProfit;

    @Column(length = 64)
    private String assignee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderLineStatus status;

    private Long supplierId;

    private Long skuId;

    @Column(length = 512)
    private String remarks;

    private LocalDate invoiceDate;

    @Column(precision = 18, scale = 4)
    private BigDecimal invoiceAmount;

    @Column(nullable = false, precision = 8, scale = 4)
    private BigDecimal taxRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SettlementStatus settlementStatus;

    @Column(length = 64)
    private String salesGroup;

    @Column(length = 128)
    private String customerOrderDept;

    @Column(length = 64)
    private String customerOrderContact;

    @Column(length = 64)
    private String customerPurchaser;

    @Column(length = 512)
    private String customerDescription;

    @Column(precision = 18, scale = 4)
    private BigDecimal salesPriceInTax;

    @Column(precision = 18, scale = 4)
    private BigDecimal salesAmountInTax;

    @Column(precision = 18, scale = 4)
    private BigDecimal costPriceInTax;

    @Column(precision = 18, scale = 4)
    private BigDecimal costAmountInTax;

    @Column(length = 256)
    private String attachmentNote;

    @Column(length = 64)
    private String supplierContact;

    @Column(length = 128)
    private String supplierContactInfo;

    @Column(precision = 18, scale = 4)
    private BigDecimal taxAmount;

    @Column(precision = 18, scale = 4)
    private BigDecimal rentExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal salaryExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal otherExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal grossProfitInTax;

    @Column(precision = 18, scale = 4)
    private BigDecimal netProfitExTax;

    @Column(precision = 18, scale = 4)
    private BigDecimal netProfitInTax;

    @Column(precision = 8, scale = 4)
    private BigDecimal netProfitRate;

    protected OrderLine() {
    }

    public OrderLine(
            Long orderGroupId,
            Long customerId,
            LocalDate orderDate,
            String poNo1,
            String poNo2,
            String poNo3,
            String customerPartNo,
            String productId,
            String productName,
            String model,
            String brand,
            BigDecimal quantity,
            String unit,
            BigDecimal salesPrice,
            BigDecimal costPrice,
            BigDecimal salesAmount,
            BigDecimal costAmount,
            BigDecimal grossProfit,
            String assignee,
            OrderLineStatus status,
            Long supplierId,
            Long skuId,
            String remarks,
            BigDecimal taxRate,
            SettlementStatus settlementStatus,
            String salesGroup
    ) {
        this.orderGroupId = orderGroupId;
        this.customerId = customerId;
        this.orderDate = orderDate;
        this.poNo1 = poNo1;
        this.poNo2 = poNo2;
        this.poNo3 = poNo3;
        this.customerPartNo = customerPartNo;
        this.productId = productId;
        this.productName = productName;
        this.model = model;
        this.brand = brand;
        this.quantity = quantity;
        this.unit = unit;
        this.salesPrice = salesPrice;
        this.costPrice = costPrice;
        this.salesAmount = salesAmount;
        this.costAmount = costAmount;
        this.grossProfit = grossProfit;
        this.assignee = assignee;
        this.status = status;
        this.supplierId = supplierId;
        this.skuId = skuId;
        this.remarks = remarks;
        this.taxRate = taxRate;
        this.settlementStatus = settlementStatus;
        this.salesGroup = salesGroup;
    }

    public void updateEditableFields(String assignee, Long supplierId, BigDecimal costPrice, String unit, String remarks) {
        this.assignee = assignee;
        this.supplierId = supplierId;
        this.costPrice = costPrice;
        this.unit = unit;
        this.remarks = remarks;
    }

    public void replaceImportedFields(
            Long orderGroupId,
            Long customerId,
            LocalDate orderDate,
            String poNo1,
            String poNo2,
            String poNo3,
            String customerPartNo,
            String productId,
            String productName,
            String model,
            String brand,
            BigDecimal quantity,
            String unit,
            BigDecimal salesPrice,
            BigDecimal costPrice,
            BigDecimal salesAmount,
            BigDecimal costAmount,
            BigDecimal grossProfit,
            String assignee,
            OrderLineStatus status,
            Long supplierId,
            Long skuId,
            String remarks,
            String salesGroup
    ) {
        this.orderGroupId = orderGroupId;
        this.customerId = customerId;
        this.orderDate = orderDate;
        this.poNo1 = poNo1;
        this.poNo2 = poNo2;
        this.poNo3 = poNo3;
        this.customerPartNo = customerPartNo;
        this.productId = productId;
        this.productName = productName;
        this.model = model;
        this.brand = brand;
        this.quantity = quantity;
        this.unit = unit;
        this.salesPrice = salesPrice;
        this.costPrice = costPrice;
        this.salesAmount = salesAmount;
        this.costAmount = costAmount;
        this.grossProfit = grossProfit;
        this.assignee = assignee;
        this.status = status;
        this.supplierId = supplierId;
        this.skuId = skuId;
        this.remarks = remarks;
        this.salesGroup = salesGroup;
    }

    public void updateAmounts(
            BigDecimal salesAmount,
            BigDecimal costAmount,
            BigDecimal grossProfit,
            BigDecimal salesPriceInTax,
            BigDecimal salesAmountInTax,
            BigDecimal costPriceInTax,
            BigDecimal costAmountInTax,
            BigDecimal grossProfitInTax
    ) {
        this.salesAmount = salesAmount;
        this.costAmount = costAmount;
        this.grossProfit = grossProfit;
        this.salesPriceInTax = salesPriceInTax;
        this.salesAmountInTax = salesAmountInTax;
        this.costPriceInTax = costPriceInTax;
        this.costAmountInTax = costAmountInTax;
        this.grossProfitInTax = grossProfitInTax;
    }

    public void applyLedgerFields(
            LocalDate invoiceDate,
            String salesGroup,
            String customerOrderDept,
            String customerOrderContact,
            String customerPurchaser,
            String customerDescription,
            String skuCode,
            BigDecimal salesPriceInTax,
            BigDecimal salesAmountInTax,
            BigDecimal costPriceInTax,
            BigDecimal costAmountInTax,
            String attachmentNote,
            String supplierContact,
            String supplierContactInfo,
            BigDecimal taxAmount,
            BigDecimal rentExpense,
            BigDecimal salaryExpense,
            BigDecimal otherExpense,
            BigDecimal netProfitExTax,
            BigDecimal netProfitInTax,
            BigDecimal netProfitRate
    ) {
        if (invoiceDate != null) {
            this.invoiceDate = invoiceDate;
        }
        if (salesGroup != null && !salesGroup.isBlank()) {
            this.salesGroup = salesGroup.trim();
        }
        this.customerOrderDept = customerOrderDept;
        this.customerOrderContact = customerOrderContact;
        this.customerPurchaser = customerPurchaser;
        this.customerDescription = customerDescription;
        this.skuCode = skuCode;
        this.salesPriceInTax = salesPriceInTax;
        if (salesAmountInTax != null) {
            this.salesAmountInTax = salesAmountInTax;
        }
        this.costPriceInTax = costPriceInTax;
        if (costAmountInTax != null) {
            this.costAmountInTax = costAmountInTax;
        }
        this.attachmentNote = attachmentNote;
        this.supplierContact = supplierContact;
        this.supplierContactInfo = supplierContactInfo;
        this.taxAmount = taxAmount;
        this.rentExpense = rentExpense;
        this.salaryExpense = salaryExpense;
        this.otherExpense = otherExpense;
        this.netProfitExTax = netProfitExTax;
        this.netProfitInTax = netProfitInTax;
        this.netProfitRate = netProfitRate;
    }

    public void updateStatus(OrderLineStatus status) {
        this.status = status;
    }

    public void updateInvoice(LocalDate invoiceDate, BigDecimal invoiceAmount) {
        this.invoiceDate = invoiceDate;
        this.invoiceAmount = invoiceAmount;
    }

    public void updateInvoiceDate(LocalDate invoiceDate) {
        this.invoiceDate = invoiceDate;
    }

    public void markSettled() {
        this.settlementStatus = SettlementStatus.SETTLED;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderGroupId() {
        return orderGroupId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public String getPoNo1() {
        return poNo1;
    }

    public String getPoNo2() {
        return poNo2;
    }

    public String getPoNo3() {
        return poNo3;
    }

    public String getCustomerPartNo() {
        return customerPartNo;
    }

    public String getProductId() {
        return productId;
    }

    public String getSkuCode() {
        return skuCode;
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

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getSalesPrice() {
        return salesPrice;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public BigDecimal getSalesAmount() {
        return salesAmount;
    }

    public BigDecimal getCostAmount() {
        return costAmount;
    }

    public BigDecimal getGrossProfit() {
        return grossProfit;
    }

    public String getAssignee() {
        return assignee;
    }

    public OrderLineStatus getStatus() {
        return status;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public Long getSkuId() {
        return skuId;
    }

    public String getRemarks() {
        return remarks;
    }

    public LocalDate getInvoiceDate() {
        return invoiceDate;
    }

    public BigDecimal getInvoiceAmount() {
        return invoiceAmount;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public SettlementStatus getSettlementStatus() {
        return settlementStatus;
    }

    public String getSalesGroup() {
        return salesGroup;
    }

    public String getCustomerOrderDept() {
        return customerOrderDept;
    }

    public String getCustomerOrderContact() {
        return customerOrderContact;
    }

    public String getCustomerPurchaser() {
        return customerPurchaser;
    }

    public String getCustomerDescription() {
        return customerDescription;
    }

    public BigDecimal getSalesPriceInTax() {
        return salesPriceInTax;
    }

    public BigDecimal getSalesAmountInTax() {
        return salesAmountInTax;
    }

    public BigDecimal getCostPriceInTax() {
        return costPriceInTax;
    }

    public BigDecimal getCostAmountInTax() {
        return costAmountInTax;
    }

    public String getAttachmentNote() {
        return attachmentNote;
    }

    public String getSupplierContact() {
        return supplierContact;
    }

    public String getSupplierContactInfo() {
        return supplierContactInfo;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getRentExpense() {
        return rentExpense;
    }

    public BigDecimal getSalaryExpense() {
        return salaryExpense;
    }

    public BigDecimal getOtherExpense() {
        return otherExpense;
    }

    public BigDecimal getGrossProfitInTax() {
        return grossProfitInTax;
    }

    public BigDecimal getNetProfitExTax() {
        return netProfitExTax;
    }

    public BigDecimal getNetProfitInTax() {
        return netProfitInTax;
    }

    public BigDecimal getNetProfitRate() {
        return netProfitRate;
    }
}
