package com.jieyue.ordercommission.invoiceinfo;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.ImportDateParser;
import com.jieyue.ordercommission.importbatch.ImportBatch;
import com.jieyue.ordercommission.importbatch.ImportBatchRepository;
import com.jieyue.ordercommission.importbatch.ImportBatchResponse;
import com.jieyue.ordercommission.importbatch.ImportBatchType;
import com.jieyue.ordercommission.importbatch.ImportError;
import com.jieyue.ordercommission.importbatch.ImportErrorRepository;
import com.jieyue.ordercommission.importbatch.ImportErrorResponse;
import com.jieyue.ordercommission.order.OperationLogService;
import com.jieyue.ordercommission.order.OperationLogSupport;
import com.jieyue.ordercommission.order.OrderExcelParser;
import com.jieyue.ordercommission.user.UserAccount;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class InvoiceInfoImportService {

    private static final DataFormatter FORMATTER = new DataFormatter();
    private static final Set<String> OPTIONAL_BLANK_MARKERS = Set.of(
            "-", "—", "/", "N/A", "n/a", "NA", "无", "null", "NULL"
    );

    private final InvoiceInfoRepository repository;
    private final ImportBatchRepository importBatchRepository;
    private final ImportErrorRepository importErrorRepository;
    private final OperationLogService operationLogService;
    private final CurrentUserService currentUserService;
    private final InvoiceInfoOrderLineSyncService orderLineSyncService;

    public InvoiceInfoImportService(
            InvoiceInfoRepository repository,
            ImportBatchRepository importBatchRepository,
            ImportErrorRepository importErrorRepository,
            OperationLogService operationLogService,
            CurrentUserService currentUserService,
            InvoiceInfoOrderLineSyncService orderLineSyncService
    ) {
        this.repository = repository;
        this.importBatchRepository = importBatchRepository;
        this.importErrorRepository = importErrorRepository;
        this.operationLogService = operationLogService;
        this.currentUserService = currentUserService;
        this.orderLineSyncService = orderLineSyncService;
    }

    public byte[] buildTemplate() throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("开票信息导入");
            Row header = sheet.createRow(0);
            List<String> headers = InvoiceInfoColumns.IMPORT_HEADERS;
            for (int i = 0; i < headers.size(); i++) {
                header.createCell(i).setCellValue(headers.get(i));
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    @Transactional
    public ImportBatchResponse importFile(MultipartFile file) throws IOException {
        UserAccount user = currentUserService.requireCurrentUser();
        String batchNo = "INVINFO-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 8);

        var parsed = OrderExcelParser.parse(file.getInputStream());
        Sheet sheet = parsed.sheet();
        Map<String, Integer> headerIndex = parsed.headerIndex();
        List<ImportErrorResponse> errors = new ArrayList<>();
        int success = 0;

        for (int rowNum = 1; rowNum <= sheet.getLastRowNum(); rowNum++) {
            Row row = sheet.getRow(rowNum);
            if (row == null || isBlankRow(row, headerIndex)) {
                continue;
            }
            try {
                InvoiceInfoRequest request = parseRow(row, headerIndex);
                InvoiceInfo saved = repository.save(new InvoiceInfo(request, user.getUsername()));
                orderLineSyncService.syncSaved(saved);
                success++;
            } catch (ImportRowException exception) {
                errors.add(new ImportErrorResponse(
                        rowNum + 1,
                        exception.field(),
                        exception.rawValue(),
                        exception.getMessage()
                ));
            } catch (RuntimeException exception) {
                errors.add(new ImportErrorResponse(
                        rowNum + 1,
                        "系统",
                        "",
                        "行数据保存失败，请检查字段长度与格式"
                ));
            }
        }

        ImportBatch batch = importBatchRepository.save(new ImportBatch(
                batchNo,
                ImportBatchType.INVOICE_INFO,
                success,
                errors.size(),
                LocalDateTime.now()
        ));
        for (ImportErrorResponse error : errors) {
            importErrorRepository.save(new ImportError(
                    batch.getId(),
                    error.rowNum(),
                    error.field(),
                    error.rawValue(),
                    error.message()
            ));
        }
        operationLogService.logImport(
                user,
                OperationLogSupport.ENTITY_IMPORT_BATCH,
                batch.getId(),
                "开票信息导入 " + batchNo + "：成功 " + success + " 条，失败 " + errors.size() + " 条"
        );
        return ImportBatchResponse.from(batch, errors);
    }

    public byte[] exportErrors(Long batchId) throws IOException {
        ImportBatch batch = importBatchRepository.findById(batchId)
                .orElseThrow(() -> new IllegalArgumentException("导入批次不存在"));
        String importTime = batch.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        List<ImportError> errors = importErrorRepository.findByBatchIdOrderByRowNumAsc(batchId);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("开票信息导入错误明细");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("导入时间");
            header.createCell(1).setCellValue("行号");
            header.createCell(2).setCellValue("字段");
            header.createCell(3).setCellValue("原始值");
            header.createCell(4).setCellValue("错误原因");
            int rowIndex = 1;
            for (ImportError error : errors) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(importTime);
                row.createCell(1).setCellValue(error.getRowNum());
                row.createCell(2).setCellValue(error.getField());
                row.createCell(3).setCellValue(error.getRawValue());
                row.createCell(4).setCellValue(error.getMessage());
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private InvoiceInfoRequest parseRow(Row row, Map<String, Integer> headerIndex) {
        String productName = text(row, headerIndex, "商品名称");
        if (productName.isBlank()) {
            throw new ImportRowException("商品名称", productName, "商品名称不能为空");
        }
        BigDecimal quantity = parseDecimal(row, headerIndex, "订单数量");
        BigDecimal salesPrice = parseDecimal(row, headerIndex, "销售未税单价");
        BigDecimal salesPriceTaxInclusive = parseDecimal(row, headerIndex, "销售含税单价");
        BigDecimal salesAmount = parseDecimal(row, headerIndex, "销售未税总价");
        BigDecimal salesAmountTaxInclusive = parseDecimal(row, headerIndex, "销售含税总价");
        return new InvoiceInfoRequest(
                LocalDate.now().atStartOfDay(),
                text(row, headerIndex, "订单号"),
                text(row, headerIndex, "商品ID"),
                productName,
                text(row, headerIndex, "品牌"),
                text(row, headerIndex, "商品型号"),
                quantity,
                text(row, headerIndex, "单位"),
                salesPrice,
                salesPriceTaxInclusive,
                calculateAmountIfBlank(salesAmount, salesPrice, quantity),
                calculateAmountIfBlank(salesAmountTaxInclusive, salesPriceTaxInclusive, quantity),
                InvoiceInfoTaxRate.FIXED,
                parseRequiredInvoiceDate(row, headerIndex)
        );
    }

    private BigDecimal calculateAmountIfBlank(BigDecimal amount, BigDecimal unitPrice, BigDecimal quantity) {
        if (amount != null) {
            return amount;
        }
        if (unitPrice == null || quantity == null) {
            return null;
        }
        return unitPrice.multiply(quantity);
    }

    private LocalDate parseRequiredInvoiceDate(Row row, Map<String, Integer> headerIndex) {
        String raw = text(row, headerIndex, "开票日");
        if (isOptionalBlank(raw)) {
            throw new ImportRowException("开票日", raw, "开票日不能为空");
        }
        try {
            return ImportDateParser.parseOptionalCell(cell(row, headerIndex, "开票日"), "开票日");
        } catch (IllegalArgumentException exception) {
            throw new ImportRowException("开票日", raw, exception.getMessage());
        }
    }

    private String optionalText(Row row, Map<String, Integer> headerIndex, String header) {
        String raw = text(row, headerIndex, header);
        return isOptionalBlank(raw) ? "" : raw;
    }

    private BigDecimal parseOptionalDecimal(Row row, Map<String, Integer> headerIndex, String header) {
        String raw = text(row, headerIndex, header);
        if (isOptionalBlank(raw)) {
            return null;
        }
        try {
            return new BigDecimal(raw.replace(",", ""));
        } catch (NumberFormatException exception) {
            throw new ImportRowException(header, raw, header + "格式无效");
        }
    }

    private boolean isOptionalBlank(String raw) {
        if (raw == null || raw.isBlank()) {
            return true;
        }
        return OPTIONAL_BLANK_MARKERS.contains(raw.trim());
    }

    private boolean isBlankRow(Row row, Map<String, Integer> headerIndex) {
        for (String header : InvoiceInfoColumns.IMPORT_HEADERS) {
            if (!text(row, headerIndex, header).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private Cell cell(Row row, Map<String, Integer> headerIndex, String header) {
        Integer index = headerIndex.get(header);
        if (index == null) {
            return null;
        }
        return row.getCell(index);
    }

    private String text(Row row, Map<String, Integer> headerIndex, String header) {
        Cell cell = cell(row, headerIndex, header);
        if (cell == null) {
            return "";
        }
        return FORMATTER.formatCellValue(cell).trim();
    }

    private BigDecimal parseDecimal(Row row, Map<String, Integer> headerIndex, String header) {
        String raw = text(row, headerIndex, header);
        if (raw.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(raw.replace(",", ""));
        } catch (NumberFormatException exception) {
            throw new ImportRowException(header, raw, header + "格式无效");
        }
    }

    static class ImportRowException extends RuntimeException {
        private final String field;
        private final String rawValue;

        ImportRowException(String field, String rawValue, String message) {
            super(message);
            this.field = field;
            this.rawValue = rawValue;
        }

        String field() {
            return field;
        }

        String rawValue() {
            return rawValue;
        }
    }
}
