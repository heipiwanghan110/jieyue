package com.jieyue.ordercommission.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "order_groups")
public class OrderGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private LocalDate orderDate;

    @Column(length = 64)
    private String assignee;

    @Column(length = 64)
    private String salesGroup;

    @Column(nullable = false)
    private int lineCount;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal totalSalesAmount;

    @Column(nullable = false, length = 64)
    private String summaryStatus;

    protected OrderGroup() {
    }

    public OrderGroup(
            Long customerId,
            LocalDate orderDate,
            String assignee,
            String salesGroup,
            int lineCount,
            BigDecimal totalSalesAmount,
            String summaryStatus
    ) {
        this.customerId = customerId;
        this.orderDate = orderDate;
        this.assignee = assignee;
        this.salesGroup = salesGroup;
        this.lineCount = lineCount;
        this.totalSalesAmount = totalSalesAmount;
        this.summaryStatus = summaryStatus;
    }

    public void updateSummary(int lineCount, BigDecimal totalSalesAmount, String summaryStatus) {
        this.lineCount = lineCount;
        this.totalSalesAmount = totalSalesAmount;
        this.summaryStatus = summaryStatus;
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public String getAssignee() {
        return assignee;
    }

    public String getSalesGroup() {
        return salesGroup;
    }

    public int getLineCount() {
        return lineCount;
    }

    public BigDecimal getTotalSalesAmount() {
        return totalSalesAmount;
    }

    public String getSummaryStatus() {
        return summaryStatus;
    }
}
