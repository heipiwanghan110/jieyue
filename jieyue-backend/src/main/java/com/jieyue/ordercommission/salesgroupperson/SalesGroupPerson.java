package com.jieyue.ordercommission.salesgroupperson;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "sales_group_people")
public class SalesGroupPerson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String salesGroup;

    @Column(nullable = false, length = 64)
    private String personName;

    @Column(length = 64)
    private String phone;

    @Column(precision = 18, scale = 2)
    private BigDecimal salary;

    @Column(precision = 18, scale = 2)
    private BigDecimal rent;

    @Column(precision = 18, scale = 2)
    private BigDecimal taxAmount;

    @Column(precision = 18, scale = 2)
    private BigDecimal otherExpense;

    protected SalesGroupPerson() {
    }

    public SalesGroupPerson(
            String salesGroup,
            String personName,
            String phone,
            BigDecimal salary,
            BigDecimal rent,
            BigDecimal taxAmount,
            BigDecimal otherExpense
    ) {
        update(salesGroup, personName, phone, salary, rent, taxAmount, otherExpense);
    }

    public void update(
            String salesGroup,
            String personName,
            String phone,
            BigDecimal salary,
            BigDecimal rent,
            BigDecimal taxAmount,
            BigDecimal otherExpense
    ) {
        this.salesGroup = salesGroup;
        this.personName = personName;
        this.phone = phone;
        this.salary = salary;
        this.rent = rent;
        this.taxAmount = taxAmount;
        this.otherExpense = otherExpense;
    }

    public Long getId() {
        return id;
    }

    public String getSalesGroup() {
        return salesGroup;
    }

    public String getPersonName() {
        return personName;
    }

    public String getPhone() {
        return phone;
    }

    public BigDecimal getSalary() {
        return salary;
    }

    public BigDecimal getRent() {
        return rent;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getOtherExpense() {
        return otherExpense;
    }
}
