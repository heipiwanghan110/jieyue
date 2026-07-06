package com.jieyue.ordercommission.invoiceinfo;

import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;

@Service
public class InvoiceInfoOrderLineSyncService {

    private final OrderLineRepository orderLineRepository;
    private final InvoiceInfoRepository invoiceInfoRepository;

    public InvoiceInfoOrderLineSyncService(
            OrderLineRepository orderLineRepository,
            InvoiceInfoRepository invoiceInfoRepository
    ) {
        this.orderLineRepository = orderLineRepository;
        this.invoiceInfoRepository = invoiceInfoRepository;
    }

    public void syncSaved(InvoiceInfo record) {
        if (!InvoiceInfoStatusSupport.isActive(record)) {
            refreshAfterRemoved(record == null ? "" : record.getOrderNo());
            return;
        }
        String orderNo = normalize(record == null ? "" : record.getOrderNo());
        if (orderNo.isEmpty()) {
            return;
        }
        updateMatchedOrderLines(orderNo, invoiceDateOf(record));
    }

    public void refreshAfterRemoved(String orderNo) {
        String normalized = normalize(orderNo);
        if (normalized.isEmpty()) {
            return;
        }
        invoiceInfoRepository.findByOrderNo(normalized).stream()
                .filter(InvoiceInfoStatusSupport::isActive)
                .max(Comparator
                        .comparing(InvoiceInfo::getInvoiceDate, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(InvoiceInfo::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .ifPresentOrElse(
                        latest -> updateMatchedOrderLines(normalized, invoiceDateOf(latest)),
                        () -> updateMatchedOrderLines(normalized, null)
                );
    }

    private void updateMatchedOrderLines(String orderNo, LocalDate invoiceDate) {
        for (OrderLine line : orderLineRepository.findByInvoiceOrderNo(orderNo)) {
            line.updateInvoiceDate(invoiceDate);
        }
    }

    private LocalDate invoiceDateOf(InvoiceInfo record) {
        return record.getInvoiceDate();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
