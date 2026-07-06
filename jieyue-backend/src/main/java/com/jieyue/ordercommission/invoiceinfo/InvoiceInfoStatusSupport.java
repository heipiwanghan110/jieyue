package com.jieyue.ordercommission.invoiceinfo;

import java.util.Collection;
import java.util.List;

public final class InvoiceInfoStatusSupport {

    private InvoiceInfoStatusSupport() {
    }

    public static InvoiceInfoStatus resolve(InvoiceInfo record, boolean orderLinked) {
        if (record != null && record.isCustomerCancelled()) {
            return InvoiceInfoStatus.CUSTOMER_CANCELLED;
        }
        return orderLinked ? InvoiceInfoStatus.ORDER_LINKED : InvoiceInfoStatus.ORDER_UNLINKED;
    }

    public static boolean isActive(InvoiceInfo record) {
        return record != null && !record.isCustomerCancelled();
    }

    public static List<InvoiceInfo> activeOnly(Collection<InvoiceInfo> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        return records.stream().filter(InvoiceInfoStatusSupport::isActive).toList();
    }
}
