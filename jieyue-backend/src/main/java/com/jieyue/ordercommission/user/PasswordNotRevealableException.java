package com.jieyue.ordercommission.user;

public class PasswordNotRevealableException extends RuntimeException {
    public PasswordNotRevealableException() {
        super("该用户密码不可查看");
    }
}
