package com.jieyue.ordercommission.invoiceinfo;

import com.jieyue.ordercommission.importbatch.ImportBatchResponse;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/invoice-infos")
public class InvoiceInfoController {

    private final InvoiceInfoService service;
    private final InvoiceInfoImportService importService;

    public InvoiceInfoController(InvoiceInfoService service, InvoiceInfoImportService importService) {
        this.service = service;
        this.importService = importService;
    }

    @GetMapping
    public Page<InvoiceInfoResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate recordDateFrom,
            @RequestParam(required = false) LocalDate recordDateTo,
            @RequestParam(required = false) String advancedConditions
    ) {
        return service.list(page, size, orderNo, productId, productName, status, recordDateFrom, recordDateTo, advancedConditions);
    }

    @GetMapping("/{id}")
    public InvoiceInfoResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceInfoResponse create(@RequestBody InvoiceInfoRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public InvoiceInfoResponse update(@PathVariable Long id, @RequestBody InvoiceInfoRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/cancel")
    public InvoiceInfoResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @DeleteMapping
    public void delete(@RequestBody InvoiceInfoBatchDeleteRequest request) {
        service.delete(request);
    }

    @GetMapping("/import/template")
    public ResponseEntity<byte[]> downloadTemplate() throws IOException {
        return attachment("寮€绁ㄤ俊鎭鍏ユā鏉?xlsx", importService.buildTemplate());
    }

    @PostMapping("/import")
    public ImportBatchResponse importFile(@RequestParam("file") MultipartFile file) throws IOException {
        return importService.importFile(file);
    }

    @GetMapping("/import/{batchId}/errors")
    public ResponseEntity<byte[]> downloadErrors(@PathVariable Long batchId) throws IOException {
        return attachment("寮€绁ㄤ俊鎭鍏ラ敊璇槑缁?xlsx", importService.exportErrors(batchId));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate recordDateFrom,
            @RequestParam(required = false) LocalDate recordDateTo,
            @RequestParam(required = false) String advancedConditions,
            @RequestParam(required = false) String ids
    ) throws IOException {
        List<Long> idList = parseIds(ids);
        return attachment("寮€绁ㄤ俊鎭鍑?xlsx", service.export(orderNo, productId, productName, status, recordDateFrom, recordDateTo, advancedConditions, idList));
    }

    private List<Long> parseIds(String ids) {
        if (ids == null || ids.isBlank()) {
            return List.of();
        }
        return Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Long::valueOf)
                .toList();
    }

    private ResponseEntity<byte[]> attachment(String filename, byte[] body) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }
}

