package com.jieyue.ordercommission.order;



public enum OrderLineStatus {

    ORDERED("已订货"),

    ARRIVED("已到货"),

    SHIPPED("已发货"),

    CUSTOMER_CANCELLED("客户取消");



    private final String label;



    OrderLineStatus(String label) {

        this.label = label;

    }



    public String getLabel() {

        return label;

    }

}

