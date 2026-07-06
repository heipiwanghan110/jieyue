package com.jieyue.ordercommission.noorderdelivery;

import com.jieyue.ordercommission.export.DeliveryNoteService;
import org.springframework.http.HttpHeaders;
import org.springframework.data.domain.Page;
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

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/no-order-deliveries")
public class NoOrderDeliveryController {

    private final NoOrderDeliveryService service;
    private final DeliveryNoteService deliveryNoteService;

    public NoOrderDeliveryController(NoOrderDeliveryService service, DeliveryNoteService deliveryNoteService) {
        this.service = service;
        this.deliveryNoteService = deliveryNoteService;
    }

    @GetMapping
    public Page<NoOrderDeliveryResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String status
    ) {
        return service.list(page, size, customerId, productId, status);
    }

    @GetMapping("/{id}")
    public NoOrderDeliveryResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/delivery-note")
    public ResponseEntity<byte[]> printDeliveryNote(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) List<Long> ids
    ) throws IOException {
        byte[] content = deliveryNoteService.buildNoOrderDeliveryNote(customerId, productId, status, ids);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentFilename("送货单" + exportFilename()))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoOrderDeliveryResponse create(@RequestBody NoOrderDeliveryRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public NoOrderDeliveryResponse update(@PathVariable Long id, @RequestBody NoOrderDeliveryRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping
    public void delete(@RequestBody NoOrderDeliveryBatchDeleteRequest request) {
        service.delete(request);
    }

    private String exportFilename() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
    }

    private String attachmentFilename(String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename*=UTF-8''" + encoded;
    }
}
