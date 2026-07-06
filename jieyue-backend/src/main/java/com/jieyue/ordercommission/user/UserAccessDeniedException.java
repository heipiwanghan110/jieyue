package com.jieyue.ordercommission.user;

public class UserAccessDeniedException extends RuntimeException {
    public UserAccessDeniedException() {
        super("仅管理员可管理用户");
    }
}
