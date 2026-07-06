package com.jieyue.ordercommission.sku;

public class DuplicateSkuException extends RuntimeException {
    public DuplicateSkuException() {
        super("SKU已存在");
    }
}
