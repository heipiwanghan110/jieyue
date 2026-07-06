package com.jieyue.ordercommission.customer;



import jakarta.persistence.Column;

import jakarta.persistence.Entity;

import jakarta.persistence.EnumType;

import jakarta.persistence.Enumerated;

import jakarta.persistence.GeneratedValue;

import jakarta.persistence.GenerationType;

import jakarta.persistence.Id;

import jakarta.persistence.Table;



import java.util.Arrays;

import java.util.List;

import java.util.stream.Collectors;



@Entity

@Table(name = "customers")

public class Customer {



    @Id

    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;



    @Column(nullable = false, unique = true, length = 64)

    private String customerCode;



    @Column(nullable = false, length = 128)

    private String customerName;



    @Column(length = 512)

    private String aliases;



    @Column(length = 128)

    private String department;



    @Column(length = 64)

    private String orderer;



    @Column(length = 64)

    private String procurementContact;



    @Column(length = 512)

    private String contactAddress;



    @Column(length = 64)

    private String contactPerson;



    @Enumerated(EnumType.STRING)

    @Column(nullable = false, length = 16)

    private CustomerStatus status;



    @Column(length = 512)

    private String remarks;



    protected Customer() {

    }



    public Customer(

            String customerCode,

            String customerName,

            List<String> aliases,

            String department,

            String orderer,

            String procurementContact,

            String contactAddress,

            String contactPerson,

            CustomerStatus status,

            String remarks

    ) {

        this.customerCode = customerCode;

        this.customerName = customerName;

        this.aliases = encodeAliases(aliases);

        this.department = department;

        this.orderer = orderer;

        this.procurementContact = procurementContact;

        this.contactAddress = contactAddress;

        this.contactPerson = contactPerson;

        this.status = status;

        this.remarks = remarks;

    }



    public void update(

            String customerCode,

            String customerName,

            List<String> aliases,

            String department,

            String orderer,

            String procurementContact,

            String contactAddress,

            String contactPerson,

            CustomerStatus status,

            String remarks

    ) {

        this.customerCode = customerCode;

        this.customerName = customerName;

        this.aliases = encodeAliases(aliases);

        this.department = department;

        this.orderer = orderer;

        this.procurementContact = procurementContact;

        this.contactAddress = contactAddress;

        this.contactPerson = contactPerson;

        this.status = status;

        this.remarks = remarks;

    }



    public Long getId() {

        return id;

    }



    public String getCustomerCode() {

        return customerCode;

    }



    public String getCustomerName() {

        return customerName;

    }



    public List<String> getAliasList() {

        return decodeAliases(aliases);

    }



    public String getDepartment() {

        return department;

    }



    public String getOrderer() {

        return orderer;

    }



    public String getProcurementContact() {

        return procurementContact;

    }



    public String getContactAddress() {

        return contactAddress;

    }



    public String getContactPerson() {

        return contactPerson;

    }



    public CustomerStatus getStatus() {

        return status;

    }



    public String getRemarks() {

        return remarks;

    }



    public boolean matchesKeyword(String keyword) {

        String normalized = keyword.toLowerCase();

        if (customerName != null && customerName.toLowerCase().contains(normalized)) {

            return true;

        }

        if (customerCode != null && customerCode.toLowerCase().contains(normalized)) {

            return true;

        }

        return getAliasList().stream().anyMatch(alias -> alias.toLowerCase().contains(normalized));

    }



    static String encodeAliases(List<String> aliases) {

        if (aliases == null || aliases.isEmpty()) {

            return "";

        }

        return aliases.stream()

                .map(String::trim)

                .filter(alias -> !alias.isEmpty())

                .collect(Collectors.joining(","));

    }



    static List<String> decodeAliases(String aliases) {

        if (aliases == null || aliases.isBlank()) {

            return List.of();

        }

        return Arrays.stream(aliases.split(","))

                .map(String::trim)

                .filter(alias -> !alias.isEmpty())

                .toList();

    }

}

