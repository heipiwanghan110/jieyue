package com.jieyue.ordercommission.sku;

public class SkuNotFoundException extends RuntimeException {
    public SkuNotFoundException() {
        super("SKU不存在");
    }
}
