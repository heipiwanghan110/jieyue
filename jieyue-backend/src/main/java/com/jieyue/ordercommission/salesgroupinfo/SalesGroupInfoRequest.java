package com.jieyue.ordercommission.salesgroupinfo;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record SalesGroupInfoRequest(
        @NotBlank String companyShortName,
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
