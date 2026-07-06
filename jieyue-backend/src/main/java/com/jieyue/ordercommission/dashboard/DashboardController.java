package com.jieyue.ordercommission.dashboard;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "UP",
                "service", "order-commission-system"
        );
    }

    @GetMapping("/dashboard/summary")
    public DashboardSummary dashboardSummary(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String monthFrom,
            @RequestParam(required = false) String monthTo
    ) {
        return dashboardService.getSummary(month, monthFrom, monthTo);
    }

    @GetMapping("/dashboard/sales-groups/export")
    public ResponseEntity<byte[]> exportSalesGroupStatistics(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String monthFrom,
            @RequestParam(required = false) String monthTo
    ) throws IOException {
        String filenameLabel = dashboardService.resolveMonthRangeLabel(month, monthFrom, monthTo);
        return attachment("销售组维度统计-" + filenameLabel + ".xlsx", dashboardService.exportSalesGroupStatistics(month, monthFrom, monthTo));
    }

    @PutMapping("/dashboard/sales-groups/{salesGroup}/expenses")
    public SalesGroupDashboardRow updateSalesGroupExpenses(
            @PathVariable String salesGroup,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String monthFrom,
            @RequestParam(required = false) String monthTo,
            @RequestBody SalesGroupDashboardExpenseRequest request
    ) {
        return dashboardService.updateSalesGroupExpenses(salesGroup, month, monthFrom, monthTo, request);
    }

    private ResponseEntity<byte[]> attachment(String filename, byte[] body) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }
}
