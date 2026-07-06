package com.jieyue.ordercommission.user;

public class InvalidAdminPasswordException extends RuntimeException {
    public InvalidAdminPasswordException() {
        super("管理员密码错误");
    }
}
