package com.jieyue.ordercommission.supplier;

public class SupplierNotFoundException extends RuntimeException {
    public SupplierNotFoundException() {
        super("供应商不存在");
    }
}
