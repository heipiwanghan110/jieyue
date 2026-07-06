package com.jieyue.ordercommission.order;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderLineInvoiceCompletionTest {

    @Test
    void treatsMissingInvoicesAsNotInvoiced() {
        OrderLine line = sampleLine(new BigDecimal("10"));

        assertEquals(OrderLineInvoiceCompletion.NOT_INVOICED, OrderLineInvoiceCompletion.status(line, java.util.List.of()));
    }

    @Test
    void matchesFilterValue() {
        assertTrue(OrderLineInvoiceCompletion.matchesFilter("已完成", OrderLineInvoiceCompletion.COMPLETED));
        assertTrue(OrderLineInvoiceCompletion.matchesFilter("", OrderLineInvoiceCompletion.NOT_INVOICED));
    }

    @Test
    void collectsOrderNoVariants() {
        OrderLine line = sampleLine(new BigDecimal("10"));

        assertTrue(OrderLineInvoiceCompletion.orderNoVariants(line).contains("P1P2"));
        assertTrue(OrderLineInvoiceCompletion.orderNoVariants(line).contains("P1-P2"));
    }

    @Test
    void orderNoVariantsIgnorePoNo3OnlyLines() {
        OrderLine line = sampleLine(new BigDecimal("10"));
        line.replaceImportedFields(
                line.getOrderGroupId(),
                line.getCustomerId(),
                line.getOrderDate(),
                null,
                null,
                "PO-ONLY-3",
                line.getCustomerPartNo(),
                line.getProductId(),
                line.getProductName(),
                line.getModel(),
                line.getBrand(),
                line.getQuantity(),
                line.getUnit(),
                line.getSalesPrice(),
                line.getCostPrice(),
                line.getSalesAmount(),
                line.getCostAmount(),
                line.getGrossProfit(),
                line.getAssignee(),
                line.getStatus(),
                line.getSupplierId(),
                line.getSkuId(),
                line.getRemarks(),
                line.getSalesGroup()
        );

        assertTrue(OrderLineInvoiceCompletion.orderNoVariants(line).isEmpty());
        assertEquals(
                OrderLineInvoiceCompletion.NOT_INVOICED,
                OrderLineInvoiceCompletion.status(line, java.util.List.of())
        );
    }

    private OrderLine sampleLine(BigDecimal quantity) {
        return new OrderLine(
                1L,
                1L,
                LocalDate.parse("2026-06-01"),
                "P1",
                "P2",
                null,
                null,
                "PID",
                "Product",
                null,
                null,
                quantity,
                "EA",
                null,
                null,
                null,
                null,
                null,
                null,
                OrderLineStatus.ORDERED,
                null,
                null,
                null,
                new BigDecimal("0.13"),
                SettlementStatus.UNSETTLED,
                null
        );
    }
}
