package com.jieyue.ordercommission.user;

public class LastAdminException extends RuntimeException {
    public LastAdminException() {
        super("系统至少保留一名管理员");
    }
}
