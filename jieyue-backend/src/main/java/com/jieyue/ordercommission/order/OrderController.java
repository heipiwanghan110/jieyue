package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.export.ExportService;
import com.jieyue.ordercommission.export.DeliveryNoteService;
import com.jieyue.ordercommission.importbatch.ImportBatchResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final DateTimeFormatter EXPORT_FILENAME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderService orderService;
    private final ExportService exportService;
    private final DeliveryNoteService deliveryNoteService;

    public OrderController(OrderService orderService, ExportService exportService, DeliveryNoteService deliveryNoteService) {
        this.orderService = orderService;
        this.exportService = exportService;
        this.deliveryNoteService = deliveryNoteService;
    }

    @GetMapping("/import/template")
    public ResponseEntity<byte[]> downloadTemplate() throws IOException {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentFilename("订单导入标准模板.xlsx"))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(orderService.buildStandardTemplate());
    }

    @PostMapping("/import")
    public ImportBatchResponse importOrders(@RequestParam("file") MultipartFile file) throws IOException {
        return orderService.importStandardOrders(file);
    }

    @GetMapping("/lines")
    public PagedOrderLineResponse listLines(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) OrderLineStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate orderDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate orderDateTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate invoiceDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate invoiceDateTo,
            @RequestParam(required = false) String invoiceCompletionStatus,
            @RequestParam(required = false) String advancedConditions
    ) {
        return orderService.listLines(
                page,
                size,
                customerId,
                orderNo,
                productId,
                productName,
                model,
                brand,
                status,
                orderDateFrom,
                orderDateTo,
                invoiceDateFrom,
                invoiceDateTo,
                invoiceCompletionStatus,
                advancedConditions
        );
    }

    @GetMapping("/lines/export")
    public ResponseEntity<byte[]> exportLines(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) OrderLineStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate orderDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate orderDateTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate invoiceDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate invoiceDateTo,
            @RequestParam(required = false) String invoiceCompletionStatus,
            @RequestParam(required = false) String advancedConditions,
            @RequestParam(required = false) List<Long> ids
    ) throws IOException {
        byte[] content = exportService.exportOrderLines(
                customerId,
                orderNo,
                productId,
                productName,
                model,
                brand,
                status,
                orderDateFrom,
                orderDateTo,
                invoiceDateFrom,
                invoiceDateTo,
                invoiceCompletionStatus,
                advancedConditions,
                ids
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentFilename(exportFilename()))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @GetMapping("/lines/delivery-note")
    public ResponseEntity<byte[]> printDeliveryNote(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) OrderLineStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate orderDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate orderDateTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate invoiceDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate invoiceDateTo,
            @RequestParam(required = false) String invoiceCompletionStatus,
            @RequestParam(required = false) String advancedConditions,
            @RequestParam(required = false) List<Long> ids
    ) throws IOException {
        byte[] content = deliveryNoteService.buildDeliveryNote(
                customerId,
                orderNo,
                productId,
                productName,
                model,
                brand,
                status,
                orderDateFrom,
                orderDateTo,
                invoiceDateFrom,
                invoiceDateTo,
                invoiceCompletionStatus,
                advancedConditions,
                ids
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentFilename("閫佽揣鍗?" + exportFilename()))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @DeleteMapping("/lines")
    public void deleteLines(@RequestBody OrderLineBatchDeleteRequest request) {
        orderService.deleteLines(request.ids());
    }

    private String exportFilename() {
        return LocalDateTime.now().format(EXPORT_FILENAME_FORMATTER) + ".xlsx";
    }

    private String attachmentFilename(String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename*=UTF-8''" + encoded;
    }

    @GetMapping("/groups")
    public List<OrderGroupResponse> listGroups() {
        return orderService.listGroups();
    }

    @GetMapping("/lines/{id}")
    public OrderLineResponse getLine(@PathVariable Long id) {
        return orderService.getLine(id);
    }

    @PostMapping("/lines")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderLineResponse createLine(@RequestBody OrderLineCreateRequest request) {
        return orderService.createLine(request);
    }

    @PutMapping("/lines/{id}")
    public OrderLineResponse updateLine(@PathVariable Long id, @RequestBody OrderLineUpdateRequest request) {
        return orderService.updateLine(id, request);
    }

    @PostMapping("/lines/{id}/status")
    public OrderLineResponse updateStatus(@PathVariable Long id, @RequestBody OrderStatusUpdateRequest request) {
        return orderService.updateStatus(id, request);
    }

    @GetMapping("/lines/{id}/logs")
    public List<OperationLogResponse> getLogs(@PathVariable Long id) {
        return orderService.getLogs(id);
    }

    @GetMapping("/lines/{id}/attachments")
    public List<OrderAttachmentResponse> listAttachments(@PathVariable Long id) {
        return orderService.listAttachments(id);
    }

    @PostMapping("/lines/{id}/attachments")
    public OrderAttachmentResponse uploadAttachment(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        return orderService.uploadAttachment(id, file);
    }

    @GetMapping("/lines/{id}/attachments/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @PathVariable Long id,
            @PathVariable Long attachmentId
    ) throws IOException {
        OrderService.AttachmentDownload download = orderService.downloadAttachment(id, attachmentId);
        byte[] content = java.nio.file.Files.readAllBytes(download.path());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + download.attachment().getFileName())
                .contentType(MediaType.parseMediaType(
                        download.attachment().getContentType() != null
                                ? download.attachment().getContentType()
                                : MediaType.APPLICATION_OCTET_STREAM_VALUE
                ))
                .body(content);
    }

    @DeleteMapping("/lines/{id}/attachments/{attachmentId}")
    public void deleteAttachment(@PathVariable Long id, @PathVariable Long attachmentId) {
        orderService.deleteAttachment(id, attachmentId);
    }
}
