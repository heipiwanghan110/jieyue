package com.jieyue.ordercommission.supplier;

public enum SupplierStatus {
    ACTIVE("正常"),
    PENDING("待确认"),
    DISABLED("停用");

    private final String label;

    SupplierStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
