package com.jieyue.ordercommission.supplier;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "suppliers")
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 128)
    private String supplierName;

    @Column(length = 64)
    private String contactPerson;

    @Column(length = 64)
    private String contactInfo;

    @Column(length = 128)
    private String mainCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SupplierStatus status;

    @Column(length = 512)
    private String remarks;

    protected Supplier() {
    }

    public Supplier(
            String supplierName,
            String contactPerson,
            String contactInfo,
            String mainCategory,
            SupplierStatus status,
            String remarks
    ) {
        this.supplierName = supplierName;
        this.contactPerson = contactPerson;
        this.contactInfo = contactInfo;
        this.mainCategory = mainCategory;
        this.status = status;
        this.remarks = remarks;
    }

    public void update(
            String supplierName,
            String contactPerson,
            String contactInfo,
            String mainCategory,
            SupplierStatus status,
            String remarks
    ) {
        this.supplierName = supplierName;
        this.contactPerson = contactPerson;
        this.contactInfo = contactInfo;
        this.mainCategory = mainCategory;
        this.status = status;
        this.remarks = remarks;
    }

    public Long getId() {
        return id;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public String getContactInfo() {
        return contactInfo;
    }

    public String getMainCategory() {
        return mainCategory;
    }

    public SupplierStatus getStatus() {
        return status;
    }

    public String getRemarks() {
        return remarks;
    }

    public boolean matchesKeyword(String keyword) {
        String normalized = keyword.toLowerCase();
        if (supplierName != null && supplierName.toLowerCase().contains(normalized)) {
            return true;
        }
        return contactPerson != null && contactPerson.toLowerCase().contains(normalized);
    }
}
