package com.jieyue.ordercommission.customer;

public class DuplicateCustomerCodeException extends RuntimeException {
    public DuplicateCustomerCodeException() {
        super("客户编号已存在");
    }
}
