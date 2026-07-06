package com.jieyue.ordercommission.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class OrderGroupSummaryHelper {

    private OrderGroupSummaryHelper() {
    }

    public static String summarize(List<OrderLine> lines) {
        if (lines.isEmpty()) {
            return "无";
        }
        Set<OrderLineStatus> statuses = lines.stream()
                .map(OrderLine::getStatus)
                .collect(Collectors.toSet());
        if (statuses.size() == 1) {
            return statuses.iterator().next().getLabel();
        }
        if (contains(statuses, OrderLineStatus.ARRIVED) && statuses.size() > 1) {
            return "部分到货";
        }
        if (contains(statuses, OrderLineStatus.SHIPPED) && statuses.size() > 1) {
            return "部分发货";
        }
        return "混合状态";
    }

    public static BigDecimal totalSalesAmount(List<OrderLine> lines) {
        return lines.stream()
                .map(OrderLine::getSalesAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static boolean contains(Set<OrderLineStatus> statuses, OrderLineStatus status) {
        return statuses.contains(status);
    }
}
