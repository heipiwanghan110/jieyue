package com.jieyue.ordercommission.invoiceinfo;

import java.math.BigDecimal;

public final class InvoiceInfoTaxRate {

    /** 固定税率 113%，存储为含税系数 1.13，界面展示时乘以 100 即为 113%。 */
    public static final BigDecimal FIXED = new BigDecimal("1.13");

    private InvoiceInfoTaxRate() {
    }
}
