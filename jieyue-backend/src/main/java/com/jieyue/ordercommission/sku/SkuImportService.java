package com.jieyue.ordercommission.sku;

import com.jieyue.ordercommission.auth.CurrentUserService;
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
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SkuImportService {

    private static final Logger log = LoggerFactory.getLogger(SkuImportService.class);

    private static final int LIMIT_CUSTOMER_PART_NO = 64;
    private static final int LIMIT_PRODUCT_ID = 64;
    private static final int LIMIT_CUSTOMER_DESCRIPTION = 256;
    private static final int LIMIT_PRODUCT_NAME = 128;
    private static final int LIMIT_MODEL = 256;
    private static final int LIMIT_BRAND = 64;
    private static final int LIMIT_UNIT = 32;
    private static final int LIMIT_COMMISSION_PERSONNEL = 128;
    private static final int LIMIT_BENEFICIARY = 64;

    private static final String[] TEMPLATE_HEADERS = SkuCommissionFields.importTemplateHeaders();
    private static final int TEMPLATE_MAX_DATA_ROWS = 1000;
    private static final int[] COMMISSION_RATE_COLUMNS = SkuCommissionFields.importCommissionRateColumnIndexes();

    private final SkuRepository skuRepository;
    private final ImportBatchRepository importBatchRepository;
    private final ImportErrorRepository importErrorRepository;
    private final SkuCommissionRateRepository skuCommissionRateRepository;
    private final OperationLogService operationLogService;
    private final CurrentUserService currentUserService;

    public SkuImportService(
            SkuRepository skuRepository,
            ImportBatchRepository importBatchRepository,
            ImportErrorRepository importErrorRepository,
            SkuCommissionRateRepository skuCommissionRateRepository,
            OperationLogService operationLogService,
            CurrentUserService currentUserService
    ) {
        this.skuRepository = skuRepository;
        this.importBatchRepository = importBatchRepository;
        this.importErrorRepository = importErrorRepository;
        this.skuCommissionRateRepository = skuCommissionRateRepository;
        this.operationLogService = operationLogService;
        this.currentUserService = currentUserService;
    }

    public byte[] buildTemplate() throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("SKU导入");
            Row header = sheet.createRow(0);
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                header.createCell(i).setCellValue(TEMPLATE_HEADERS[i]);
            }
            applyCommissionRateValidation(workbook, sheet);
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private void applyCommissionRateValidation(XSSFWorkbook workbook, Sheet sheet) {
        DataFormat dataFormat = workbook.createDataFormat();
        CellStyle percentageStyle = workbook.createCellStyle();
        DataValidationHelper helper = sheet.getDataValidationHelper();
        percentageStyle.setDataFormat(dataFormat.getFormat("0.0###\\%"));

        for (int column : COMMISSION_RATE_COLUMNS) {
            sheet.setDefaultColumnStyle(column, percentageStyle);
            String cellRef = CellReference.convertNumToColString(column) + "2";
            DataValidationConstraint constraint = helper.createCustomConstraint(
                    "OR(ISBLANK(" + cellRef + "),AND(ISNUMBER(" + cellRef + ")," + cellRef
                            + ">=0," + cellRef + "<=100,ROUND(" + cellRef + ",4)=" + cellRef + "))"
            );
            CellRangeAddressList addressList = new CellRangeAddressList(1, TEMPLATE_MAX_DATA_ROWS, column, column);
            DataValidation validation = helper.createValidation(constraint, addressList);
            validation.setShowErrorBox(true);
            validation.createErrorBox("提成比例格式错误", "请输入 0 到 100 之间的数字，最多4位小数，例如输入 10 会显示为 10%");
            validation.setShowPromptBox(true);
            validation.createPromptBox("提成比例", "请输入数字，最多4位小数，例如输入 10 会显示为 10%");
            sheet.addValidationData(validation);
        }
    }

    @Transactional
    public ImportBatchResponse importSkus(MultipartFile file) throws IOException {
        UserAccount user = currentUserService.requireCurrentUser();
        log.info("SKU import started: user={}, file={}, size={}",
                user.getUsername(), file.getOriginalFilename(), file.getSize());
        String batchNo = "SKU-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + UUID.randomUUID().toString().substring(0, 8);

        var parsed = OrderExcelParser.parse(file.getInputStream());
        Sheet sheet = parsed.sheet();
        Map<String, Integer> headerIndex = parsed.headerIndex();
        List<ImportErrorResponse> errors = new ArrayList<>();
        int success = 0;

        for (int rowNum = 1; rowNum <= sheet.getLastRowNum(); rowNum++) {
            Row row = sheet.getRow(rowNum);
            if (row == null) {
                continue;
            }
            try {
                processRow(row, headerIndex);
                success++;
            } catch (ImportRowException exception) {
                log.warn("SKU import row {} rejected: {}", rowNum + 1, exception.getMessage());
                errors.add(new ImportErrorResponse(
                        rowNum + 1,
                        exception.field(),
                        exception.rawValue(),
                        exception.getMessage()
                ));
            } catch (RuntimeException exception) {
                log.error("SKU import row {} unexpected error", rowNum + 1, exception);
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
                ImportBatchType.SKU,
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
                "SKU导入 " + batchNo + "：成功 " + success + " 条，失败 " + errors.size() + " 条"
        );

        log.info("SKU import finished: batchNo={}, success={}, fail={}", batchNo, success, errors.size());
        return ImportBatchResponse.from(batch, errors);
    }

    public byte[] exportErrors(Long batchId) throws IOException {
        ImportBatch batch = importBatchRepository.findById(batchId)
                .orElseThrow(() -> new IllegalArgumentException("导入批次不存在"));
        String importTime = batch.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        List<ImportError> errors = importErrorRepository.findByBatchIdOrderByRowNumAsc(batchId);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("SKU导入错误明细");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("导入时间");
            header.createCell(1).setCellValue("行号");
            header.createCell(2).setCellValue("字段");
            header.createCell(3).setCellValue("原始值");
            header.createCell(4).setCellValue("错误原因");
            int i = 1;
            for (ImportError error : errors) {
                Row row = sheet.createRow(i++);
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

    private void processRow(Row row, Map<String, Integer> headerIndex) {
        String customerPartNo = cell(row, headerIndex, "客户料号Code");
        String productId = cell(row, headerIndex, "商品ID");
        String customerDescription = cell(row, headerIndex, "客户描述");
        String productName = cell(row, headerIndex, "商品名称");
        String model = cell(row, headerIndex, "商品型号");
        String brand = cell(row, headerIndex, "品牌");
        String unit = cell(row, headerIndex, "单位");

        if (customerPartNo.isEmpty() && productId.isEmpty()) {
            throw new ImportRowException("客户料号Code/商品ID", "", "客户料号Code和商品ID不能同时为空");
        }
        if (productName.isEmpty()) {
            throw new ImportRowException("商品名称", productName, "商品名称不能为空");
        }

        validateLength("客户料号Code", customerPartNo, LIMIT_CUSTOMER_PART_NO);
        validateLength("商品ID", productId, LIMIT_PRODUCT_ID);
        validateLength("客户描述", customerDescription, LIMIT_CUSTOMER_DESCRIPTION);
        validateLength("商品名称", productName, LIMIT_PRODUCT_NAME);
        validateLength("商品型号", model, LIMIT_MODEL);
        validateLength("品牌", brand, LIMIT_BRAND);
        validateLength("单位", unit, LIMIT_UNIT);

        List<ImportedCommissionRate> commissionRates = parseCommissionRates(row, headerIndex);
        String commissionPersonnel = deriveCommissionPersonnel(commissionRates);
        validateLength("销售提成人员", commissionPersonnel, LIMIT_COMMISSION_PERSONNEL);
        Optional<Sku> existing = findExistingSku(customerPartNo, productId);

        if (existing.isPresent()) {
            Sku sku = existing.get();
            sku.update(
                    emptyToNull(customerPartNo),
                    emptyToNull(productId),
                    customerDescription,
                    productName,
                    model,
                    brand,
                    unit,
                    commissionPersonnel,
                    sku.getSalesCount(),
                    sku.getSalesUntaxedTotal()
            );
            saveCommissionRates(sku.getId(), commissionRates);
            return;
        }

        Sku sku = skuRepository.save(new Sku(
                emptyToNull(customerPartNo),
                emptyToNull(productId),
                customerDescription,
                productName,
                model,
                brand,
                unit,
                commissionPersonnel,
                0,
                null,
                SkuStatus.ACTIVE
        ));
        saveCommissionRates(sku.getId(), commissionRates);
    }

    private List<ImportedCommissionRate> parseCommissionRates(Row row, Map<String, Integer> headerIndex) {
        List<ImportedCommissionRate> rates = new ArrayList<>();
        for (int i = 1; i <= SkuCommissionFields.MAX_RATES; i++) {
            String beneficiaryHeader = "提成人员" + i;
            String rateHeader = "提成比例" + i;
            String beneficiary = cell(row, headerIndex, beneficiaryHeader).trim();
            String rawRate = cell(row, headerIndex, rateHeader);
            if (beneficiary.isEmpty() && rawRate.isBlank()) {
                continue;
            }
            if (beneficiary.isEmpty()) {
                throw new ImportRowException(beneficiaryHeader, beneficiary, beneficiaryHeader + "不能为空");
            }
            if (rawRate.isBlank()) {
                continue;
            }
            validateLength(beneficiaryHeader, beneficiary, LIMIT_BENEFICIARY);
            BigDecimal rate = parseCommissionRate(rateHeader, rawRate);
            rates.add(new ImportedCommissionRate(beneficiary, rate, rates.size() + 1));
        }
        return rates;
    }

    private Optional<Sku> findExistingSku(String customerPartNo, String productId) {
        boolean hasPartNo = customerPartNo != null && !customerPartNo.isBlank();
        boolean hasProductId = productId != null && !productId.isBlank();
        if (hasPartNo && hasProductId) {
            return skuRepository.findByCustomerPartNoAndProductId(customerPartNo, productId);
        }
        if (hasPartNo) {
            return skuRepository.findFirstByCustomerPartNo(customerPartNo);
        }
        if (hasProductId) {
            return skuRepository.findFirstByProductId(productId);
        }
        return Optional.empty();
    }

    private BigDecimal parseCommissionRate(String field, String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new ImportRowException(field, rawValue == null ? "" : rawValue, field + "不能为空");
        }
        String normalized = rawValue.trim().replace(",", "");
        if (!normalized.endsWith("%")) {
            throw new ImportRowException(field, rawValue, field + "必须填写百分比数字，例如 10%");
        }
        normalized = normalized.substring(0, normalized.length() - 1).trim();
        if (!normalized.matches("\\d+(\\.\\d{1,4})?")) {
            throw new ImportRowException(field, rawValue, field + "最多只能填写4位小数");
        }
        try {
            BigDecimal rate = new BigDecimal(normalized);
            rate = rate.divide(BigDecimal.valueOf(100));
            SkuCommissionFields.validate(rate);
            return rate;
        } catch (ArithmeticException | IllegalArgumentException exception) {
            throw new ImportRowException(field, rawValue, field + "格式无效");
        }
    }

    private String deriveCommissionPersonnel(List<ImportedCommissionRate> rates) {
        return rates.stream()
                .map(ImportedCommissionRate::beneficiary)
                .collect(Collectors.joining("；"));
    }

    private void saveCommissionRates(Long skuId, List<ImportedCommissionRate> rates) {
        skuCommissionRateRepository.deleteBySkuId(skuId);
        for (ImportedCommissionRate rate : rates) {
            skuCommissionRateRepository.save(new SkuCommissionRate(
                    skuId,
                    rate.beneficiary(),
                    rate.rate(),
                    rate.sortOrder()
            ));
        }
    }

    private String cell(Row row, Map<String, Integer> headerIndex, String header) {
        return OrderExcelParser.getCellValue(row, headerIndex, header);
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validateLength(String field, String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (value.length() > maxLength) {
            throw new ImportRowException(field, value, field + "长度不能超过" + maxLength + "个字符");
        }
    }

    private record ImportedCommissionRate(String beneficiary, BigDecimal rate, int sortOrder) {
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
