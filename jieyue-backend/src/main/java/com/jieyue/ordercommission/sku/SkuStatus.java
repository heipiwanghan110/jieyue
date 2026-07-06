package com.jieyue.ordercommission.sku;

public enum SkuStatus {
    ACTIVE("正常"),
    DISABLED("停用");

    private final String label;

    SkuStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
