package com.jieyue.ordercommission.commission;

import com.jieyue.ordercommission.common.MonthRange;
import com.jieyue.ordercommission.export.ExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/commission")
public class CommissionController {

    private final CommissionService commissionService;
    private final ExportService exportService;

    public CommissionController(CommissionService commissionService, ExportService exportService) {
        this.commissionService = commissionService;
        this.exportService = exportService;
    }

    @GetMapping("/report")
    public CommissionReportResponse queryReport(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String monthFrom,
            @RequestParam(required = false) String monthTo
    ) {
        return commissionService.queryReport(month, monthFrom, monthTo);
    }

    @GetMapping("/report/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String monthFrom,
            @RequestParam(required = false) String monthTo
    ) throws IOException {
        MonthRange range = MonthRange.resolve(month, monthFrom, monthTo);
        byte[] content = exportService.exportCommissionReport(month, monthFrom, monthTo);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=commission-report-" + range.label() + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }
}
