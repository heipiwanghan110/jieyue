package com.jieyue.ordercommission.sku;

import com.jieyue.ordercommission.common.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import java.util.List;

@RestController
@RequestMapping("/api/skus")
public class SkuController {

    private final SkuService skuService;
    private final SkuImportService skuImportService;

    public SkuController(SkuService skuService, SkuImportService skuImportService) {
        this.skuService = skuService;
        this.skuImportService = skuImportService;
    }

    @GetMapping
    public PagedResponse<SkuResponse> list(
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String partNo,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String brand,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return skuService.list(productId, partNo, productName, model, brand, page, size);
    }

    @GetMapping("/import/template")
    public ResponseEntity<byte[]> downloadTemplate() throws IOException {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentFilename("SKU导入标准模板.xlsx"))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(skuImportService.buildTemplate());
    }

    private String attachmentFilename(String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename*=UTF-8''" + encoded;
    }

    @PostMapping("/import")
    public com.jieyue.ordercommission.importbatch.ImportBatchResponse importSkus(
            @org.springframework.web.bind.annotation.RequestParam("file") MultipartFile file
    ) throws IOException {
        return skuImportService.importSkus(file);
    }

    @GetMapping("/import/{batchId}/errors")
    public ResponseEntity<byte[]> downloadErrors(@PathVariable Long batchId) throws IOException {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentFilename("SKU导入错误明细.xlsx"))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(skuImportService.exportErrors(batchId));
    }

    @PostMapping("/match")
    public SkuMatchResponse match(@Valid @RequestBody SkuMatchRequest request) {
        return skuService.match(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SkuResponse create(@Valid @RequestBody SkuRequest request) {
        return skuService.create(request);
    }

    @PutMapping("/{id}")
    public SkuResponse update(@PathVariable Long id, @Valid @RequestBody SkuRequest request) {
        return skuService.update(id, request);
    }

    @DeleteMapping
    public void deleteSkus(@RequestBody SkuBatchDeleteRequest request) {
        skuService.deleteSkus(request.ids());
    }
}
