package com.jieyue.ordercommission.invoiceinfo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceInfoStatusSupportTest {

    @Test
    void resolvesLinkedAndUnlinkedStatuses() {
        InvoiceInfo linked = new InvoiceInfo(sampleRequest("PO-1"), "admin");
        InvoiceInfo unlinked = new InvoiceInfo(sampleRequest("PO-2"), "admin");

        assertEquals(InvoiceInfoStatus.ORDER_LINKED, InvoiceInfoStatusSupport.resolve(linked, true));
        assertEquals(InvoiceInfoStatus.ORDER_UNLINKED, InvoiceInfoStatusSupport.resolve(unlinked, false));
    }

    @Test
    void cancelledStatusOverridesLinkState() {
        InvoiceInfo cancelled = new InvoiceInfo(sampleRequest("PO-3"), "admin");
        cancelled.markCustomerCancelled();

        assertEquals(InvoiceInfoStatus.CUSTOMER_CANCELLED, InvoiceInfoStatusSupport.resolve(cancelled, true));
        assertFalse(InvoiceInfoStatusSupport.isActive(cancelled));
    }

    @Test
    void activeRecordsRemainEligibleForBusinessRules() {
        InvoiceInfo active = new InvoiceInfo(sampleRequest("PO-4"), "admin");

        assertTrue(InvoiceInfoStatusSupport.isActive(active));
        assertEquals(1, InvoiceInfoStatusSupport.activeOnly(java.util.List.of(active, cancelled())).size());
    }

    private InvoiceInfo cancelled() {
        InvoiceInfo record = new InvoiceInfo(sampleRequest("PO-5"), "admin");
        record.markCustomerCancelled();
        return record;
    }

    private InvoiceInfoRequest sampleRequest(String orderNo) {
        return new InvoiceInfoRequest(
                null,
                orderNo,
                "PID",
                "Product",
                "",
                "",
                null,
                "",
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}
