package com.jieyue.ordercommission.customer;

public enum CustomerStatus {
    ACTIVE("正常"),
    DISABLED("停用");

    private final String label;

    CustomerStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
