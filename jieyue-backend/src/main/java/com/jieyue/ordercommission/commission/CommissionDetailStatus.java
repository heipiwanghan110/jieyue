package com.jieyue.ordercommission.commission;

public enum CommissionDetailStatus {
    UNSETTLED("待结算"),
    SETTLED("已结算");

    private final String label;

    CommissionDetailStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static CommissionDetailStatus fromStoredValue(String value) {
        if (value == null || value.isBlank()) {
            return UNSETTLED;
        }
        try {
            return CommissionDetailStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return SETTLED;
        }
    }
}
