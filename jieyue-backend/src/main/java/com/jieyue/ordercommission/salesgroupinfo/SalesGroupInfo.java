package com.jieyue.ordercommission.salesgroupinfo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "sales_group_infos")
public class SalesGroupInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    private String companyShortName;

    @Column(length = 256)
    private String invoiceTitle;

    @Column(length = 64)
    private String invoiceTaxNo;

    @Column(length = 512)
    private String invoiceAddress;

    @Column(length = 64)
    private String invoicePhone;

    @Column(length = 128)
    private String invoiceBankName;

    @Column(length = 64)
    private String invoiceBankAccount;

    @Column(length = 64)
    private String deliveryRecipient;

    @Column(length = 64)
    private String deliveryPhone;

    @Column(length = 512)
    private String deliveryAddress;

    @Column(length = 64)
    private String groupLeader;

    @Column(length = 512)
    private String groupMembers;

    @Column(length = 128)
    private String warehouseContact;

    protected SalesGroupInfo() {
    }

    public SalesGroupInfo(
            String companyShortName,
            String invoiceTitle,
            String invoiceTaxNo,
            String invoiceAddress,
            String invoicePhone,
            String invoiceBankName,
            String invoiceBankAccount,
            String deliveryRecipient,
            String deliveryPhone,
            String deliveryAddress,
            String groupLeader,
            List<String> groupMembers,
            String warehouseContact
    ) {
        this.companyShortName = companyShortName;
        this.invoiceTitle = invoiceTitle;
        this.invoiceTaxNo = invoiceTaxNo;
        this.invoiceAddress = invoiceAddress;
        this.invoicePhone = invoicePhone;
        this.invoiceBankName = invoiceBankName;
        this.invoiceBankAccount = invoiceBankAccount;
        this.deliveryRecipient = deliveryRecipient;
        this.deliveryPhone = deliveryPhone;
        this.deliveryAddress = deliveryAddress;
        this.groupLeader = groupLeader;
        this.groupMembers = encodeMembers(groupMembers);
        this.warehouseContact = warehouseContact;
    }

    public void update(
            String companyShortName,
            String invoiceTitle,
            String invoiceTaxNo,
            String invoiceAddress,
            String invoicePhone,
            String invoiceBankName,
            String invoiceBankAccount,
            String deliveryRecipient,
            String deliveryPhone,
            String deliveryAddress,
            String groupLeader,
            List<String> groupMembers,
            String warehouseContact
    ) {
        this.companyShortName = companyShortName;
        this.invoiceTitle = invoiceTitle;
        this.invoiceTaxNo = invoiceTaxNo;
        this.invoiceAddress = invoiceAddress;
        this.invoicePhone = invoicePhone;
        this.invoiceBankName = invoiceBankName;
        this.invoiceBankAccount = invoiceBankAccount;
        this.deliveryRecipient = deliveryRecipient;
        this.deliveryPhone = deliveryPhone;
        this.deliveryAddress = deliveryAddress;
        this.groupLeader = groupLeader;
        this.groupMembers = encodeMembers(groupMembers);
        this.warehouseContact = warehouseContact;
    }

    public Long getId() {
        return id;
    }

    public String getCompanyShortName() {
        return companyShortName;
    }

    public String getInvoiceTitle() {
        return invoiceTitle;
    }

    public String getInvoiceTaxNo() {
        return invoiceTaxNo;
    }

    public String getInvoiceAddress() {
        return invoiceAddress;
    }

    public String getInvoicePhone() {
        return invoicePhone;
    }

    public String getInvoiceBankName() {
        return invoiceBankName;
    }

    public String getInvoiceBankAccount() {
        return invoiceBankAccount;
    }

    public String getDeliveryRecipient() {
        return deliveryRecipient;
    }

    public String getDeliveryPhone() {
        return deliveryPhone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public String getGroupLeader() {
        return groupLeader;
    }

    public List<String> getGroupMemberList() {
        return decodeMembers(groupMembers);
    }

    public String getWarehouseContact() {
        return warehouseContact;
    }

    static String encodeMembers(List<String> members) {
        if (members == null || members.isEmpty()) {
            return "";
        }
        return members.stream()
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .collect(Collectors.joining(","));
    }

    static List<String> decodeMembers(String members) {
        if (members == null || members.isBlank()) {
            return List.of();
        }
        return Arrays.stream(members.split("[,，]"))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
    }
}
