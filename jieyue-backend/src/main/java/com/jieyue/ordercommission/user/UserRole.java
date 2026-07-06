package com.jieyue.ordercommission.user;

public enum UserRole {
    ADMIN("管理员"),
    SALES("销售员"),
    SALES_LEAD("销售组长"),
    WAREHOUSE("仓库");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
