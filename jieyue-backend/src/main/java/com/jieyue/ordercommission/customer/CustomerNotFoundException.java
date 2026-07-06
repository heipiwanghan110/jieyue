package com.jieyue.ordercommission.customer;

public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException() {
        super("客户不存在");
    }
}
