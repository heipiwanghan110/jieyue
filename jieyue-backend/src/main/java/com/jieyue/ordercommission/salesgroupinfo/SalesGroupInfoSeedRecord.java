package com.jieyue.ordercommission.salesgroupinfo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SalesGroupInfoSeedRecord(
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
}
