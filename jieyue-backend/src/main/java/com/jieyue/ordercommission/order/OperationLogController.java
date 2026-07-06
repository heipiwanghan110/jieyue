package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.common.PagedResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/operation-logs")
public class OperationLogController {

    private final OperationLogService operationLogService;

    public OperationLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping("/filter-options")
    public OperationLogFilterOptions filterOptions() {
        return operationLogService.filterOptions();
    }

    @GetMapping
    public PagedResponse<OperationLogResponse> list(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String operatorName,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return operationLogService.list(entityType, operatorName, action, page, size);
    }
}
