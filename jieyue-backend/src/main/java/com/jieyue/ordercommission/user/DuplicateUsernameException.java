package com.jieyue.ordercommission.user;

public class DuplicateUsernameException extends RuntimeException {
    public DuplicateUsernameException() {
        super("登录账号已存在");
    }
}
