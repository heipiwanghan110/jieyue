package com.jieyue.ordercommission.auth;

public class UserDisabledException extends RuntimeException {
    public UserDisabledException() {
        super("账号已禁用");
    }
}
