package com.jieyue.ordercommission.order;

public enum SettlementStatus {
    UNSETTLED("未结算"),
    SETTLED("已结算");

    private final String label;

    SettlementStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
