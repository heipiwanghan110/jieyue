package com.jieyue.ordercommission.order;

public class OperationLogAccessDeniedException extends RuntimeException {
    public OperationLogAccessDeniedException() {
        super("无权查看操作日志");
    }
}
