package com.jieyue.ordercommission.user;

public class CannotDisableSelfException extends RuntimeException {
    public CannotDisableSelfException() {
        super("不能禁用当前登录账号");
    }
}
