package com.jieyue.ordercommission.commission;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CommissionDetailBatchSettleRequest(@NotEmpty List<Long> detailIds) {
}
