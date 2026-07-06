package com.jieyue.ordercommission.commission;

public class CommissionDetailNotFoundException extends RuntimeException {
    public CommissionDetailNotFoundException() {
        super("提成明细不存在");
    }
}
