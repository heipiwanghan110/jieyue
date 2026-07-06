package com.jieyue.ordercommission.dashboard;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

@Entity
@Table(
        name = "sales_group_dashboard_expenses",
        uniqueConstraints = @UniqueConstraint(columnNames = {"sales_group", "stat_month"})
)
public class SalesGroupDashboardExpense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sales_group", nullable = false, length = 64)
    private String salesGroup;

    @Column(name = "stat_month", nullable = false, length = 7)
    private String month;

    @Column(precision = 18, scale = 4)
    private BigDecimal salaryExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal entertainmentExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal businessExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal rentExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal otherExpense;

    @Column(precision = 18, scale = 4)
    private BigDecimal taxExpense;

    protected SalesGroupDashboardExpense() {
    }

    public SalesGroupDashboardExpense(String salesGroup, String month) {
        this.salesGroup = salesGroup;
        this.month = month;
    }

    public void update(SalesGroupDashboardExpenseRequest request) {
        this.salaryExpense = request.salaryExpense();
        this.entertainmentExpense = request.entertainmentExpense();
        this.businessExpense = request.businessExpense();
        this.rentExpense = request.rentExpense();
        this.otherExpense = request.otherExpense();
        this.taxExpense = request.taxExpense();
    }

    public void updateManualExpenses(SalesGroupDashboardExpenseRequest request) {
        this.salaryExpense = request.salaryExpense();
        this.entertainmentExpense = request.entertainmentExpense();
        this.businessExpense = request.businessExpense();
        this.rentExpense = request.rentExpense();
        this.otherExpense = request.otherExpense();
        this.taxExpense = request.taxExpense();
    }

    public String getSalesGroup() {
        return salesGroup;
    }

    public String getMonth() {
        return month;
    }

    public BigDecimal getSalaryExpense() {
        return salaryExpense;
    }

    public BigDecimal getEntertainmentExpense() {
        return entertainmentExpense;
    }

    public BigDecimal getBusinessExpense() {
        return businessExpense;
    }

    public BigDecimal getRentExpense() {
        return rentExpense;
    }

    public BigDecimal getOtherExpense() {
        return otherExpense;
    }

    public BigDecimal getTaxExpense() {
        return taxExpense;
    }
}
