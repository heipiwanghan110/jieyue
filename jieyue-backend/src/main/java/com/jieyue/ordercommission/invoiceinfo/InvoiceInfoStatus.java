package com.jieyue.ordercommission.invoiceinfo;

public enum InvoiceInfoStatus {

    ORDER_LINKED("已关联订单"),
    ORDER_UNLINKED("未关联订单"),
    CUSTOMER_CANCELLED("客户取消开票");

    private final String label;

    InvoiceInfoStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
