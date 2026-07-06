package com.jieyue.ordercommission.salesgroupinfo;

import java.util.List;

public record SalesGroupInfoResponse(
        Long id,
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
    public static SalesGroupInfoResponse from(SalesGroupInfo info) {
        return new SalesGroupInfoResponse(
                info.getId(),
                info.getCompanyShortName(),
                info.getInvoiceTitle(),
                info.getInvoiceTaxNo(),
                info.getInvoiceAddress(),
                info.getInvoicePhone(),
                info.getInvoiceBankName(),
                info.getInvoiceBankAccount(),
                info.getDeliveryRecipient(),
                info.getDeliveryPhone(),
                info.getDeliveryAddress(),
                info.getGroupLeader(),
                info.getGroupMemberList(),
                info.getWarehouseContact()
        );
    }
}
