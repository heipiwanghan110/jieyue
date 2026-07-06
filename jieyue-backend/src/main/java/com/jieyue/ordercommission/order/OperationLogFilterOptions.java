package com.jieyue.ordercommission.order;

import java.util.List;

public record OperationLogFilterOptions(
        List<OperationLogFilterOption> modules,
        List<OperationLogFilterOption> actions
) {
}
