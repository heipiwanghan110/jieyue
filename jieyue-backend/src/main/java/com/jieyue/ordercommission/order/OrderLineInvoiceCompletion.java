package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.invoiceinfo.InvoiceInfo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class OrderLineInvoiceCompletion {

    public static final String NOT_INVOICED = "未开票";
    public static final String INCOMPLETE = "未完成";
    public static final String COMPLETED = "已完成";

    private OrderLineInvoiceCompletion() {
    }

    public static String status(OrderLine line, List<InvoiceInfo> invoices) {
        String orderNo = compactOrderNo(line);
        if (orderNo.isEmpty() || invoices == null || invoices.isEmpty()) {
            return NOT_INVOICED;
        }
        if (line.getQuantity() == null || invoices.stream().anyMatch(invoice -> invoice.getQuantity() == null)) {
            return INCOMPLETE;
        }
        BigDecimal invoiceQuantity = invoices.stream()
                .map(InvoiceInfo::getQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return invoiceQuantity.compareTo(line.getQuantity()) == 0 ? COMPLETED : INCOMPLETE;
    }

    public static boolean matchesFilter(String filter, String status) {
        if (filter == null || filter.isBlank()) {
            return true;
        }
        return filter.equals(status);
    }

    public static Map<String, List<InvoiceInfo>> indexInvoicesByOrderNo(Collection<InvoiceInfo> invoices) {
        Map<String, List<InvoiceInfo>> indexed = new HashMap<>();
        for (InvoiceInfo invoice : invoices) {
            if (invoice.getOrderNo() == null || invoice.getOrderNo().isBlank()) {
                continue;
            }
            indexed.computeIfAbsent(invoice.getOrderNo().trim(), key -> new ArrayList<>()).add(invoice);
        }
        return indexed;
    }

    public static List<InvoiceInfo> invoicesForLine(OrderLine line, Map<String, List<InvoiceInfo>> indexedInvoices) {
        List<InvoiceInfo> invoices = new ArrayList<>();
        for (String orderNo : orderNoVariants(line)) {
            List<InvoiceInfo> matches = indexedInvoices.get(orderNo);
            if (matches != null) {
                invoices.addAll(matches);
            }
        }
        return invoices;
    }

    public static Set<String> collectOrderNoVariants(Collection<OrderLine> lines) {
        Set<String> orderNos = new HashSet<>();
        for (OrderLine line : lines) {
            orderNos.addAll(orderNoVariants(line));
        }
        orderNos.remove("");
        return orderNos;
    }

    public static Set<String> orderNoVariants(OrderLine line) {
        String poNo1 = normalize(line.getPoNo1());
        String poNo2 = normalize(line.getPoNo2());
        Set<String> variants = new HashSet<>();
        String compact = poNo1 + poNo2;
        if (!compact.isEmpty()) {
            variants.add(compact);
        }
        if (poNo2.isEmpty()) {
            if (!poNo1.isEmpty()) {
                variants.add(poNo1);
            }
        } else {
            variants.add(poNo1 + "-" + poNo2);
        }
        return variants;
    }

    public static String compactOrderNo(OrderLine line) {
        return normalize(line.getPoNo1()) + normalize(line.getPoNo2());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
