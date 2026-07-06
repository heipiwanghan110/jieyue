package com.jieyue.ordercommission.invoiceinfo;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.user.UserAccount;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class InvoiceInfoService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final InvoiceInfoRepository repository;
    private final CurrentUserService currentUserService;
    private final InvoiceInfoOrderLineSyncService orderLineSyncService;
    private final OrderLineRepository orderLineRepository;
    private final ObjectMapper objectMapper;

    public InvoiceInfoService(
            InvoiceInfoRepository repository,
            CurrentUserService currentUserService,
            InvoiceInfoOrderLineSyncService orderLineSyncService,
            OrderLineRepository orderLineRepository,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.currentUserService = currentUserService;
        this.orderLineSyncService = orderLineSyncService;
        this.orderLineRepository = orderLineRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<InvoiceInfoResponse> list(
            int page,
            int size,
            String orderNo,
            String productId,
            String productName,
            String status,
            LocalDate recordDateFrom,
            LocalDate recordDateTo,
            String advancedConditions
    ) {
        currentUserService.requireCurrentUser();
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1));
        List<InvoiceInfoAdvancedCondition> advanced = parseAdvancedConditions(advancedConditions);
        String normalizedStatus = normalize(status);
        if (!advanced.isEmpty() || !normalizedStatus.isEmpty()) {
            List<InvoiceInfoResponse> all = filterByStatus(filterByAdvancedConditions(repository.searchAll(
                    normalize(orderNo),
                    normalize(productId),
                    normalize(productName),
                    startOfDay(recordDateFrom),
                    nextDayStart(recordDateTo)
            ), advanced), normalizedStatus).stream()
                    .map(record -> InvoiceInfoResponse.from(record, isOrderLinked(record)))
                    .toList();
            int fromIndex = Math.min((int) pageRequest.getOffset(), all.size());
            int toIndex = Math.min(fromIndex + pageRequest.getPageSize(), all.size());
            return new PageImpl<>(all.subList(fromIndex, toIndex), pageRequest, all.size());
        }
        return repository.search(
                normalize(orderNo),
                normalize(productId),
                normalize(productName),
                startOfDay(recordDateFrom),
                nextDayStart(recordDateTo),
                pageRequest
        ).map(record -> InvoiceInfoResponse.from(record, isOrderLinked(record)));
    }

    @Transactional(readOnly = true)
    public InvoiceInfoResponse get(Long id) {
        currentUserService.requireCurrentUser();
        InvoiceInfo record = requireRecord(id);
        return InvoiceInfoResponse.from(record, isOrderLinked(record));
    }

    @Transactional
    public InvoiceInfoResponse create(InvoiceInfoRequest request) {
        UserAccount user = currentUserService.requireCurrentUser();
        validateRequest(request);
        InvoiceInfo record = new InvoiceInfo(request, user.getUsername());
        InvoiceInfo saved = repository.save(record);
        orderLineSyncService.syncSaved(saved);
        return InvoiceInfoResponse.from(saved, isOrderLinked(saved));
    }

    @Transactional
    public InvoiceInfoResponse update(Long id, InvoiceInfoRequest request) {
        currentUserService.requireCurrentUser();
        validateRequest(request);
        InvoiceInfo record = requireRecord(id);
        String previousOrderNo = record.getOrderNo();
        record.applyOnUpdate(request);
        InvoiceInfo saved = repository.save(record);
        if (!normalize(previousOrderNo).equals(normalize(saved.getOrderNo()))) {
            orderLineSyncService.refreshAfterRemoved(previousOrderNo);
        }
        orderLineSyncService.syncSaved(saved);
        return InvoiceInfoResponse.from(saved, isOrderLinked(saved));
    }

    @Transactional
    public InvoiceInfoResponse cancel(Long id) {
        currentUserService.requireCurrentUser();
        InvoiceInfo record = requireRecord(id);
        if (!record.isCustomerCancelled()) {
            record.markCustomerCancelled();
            record = repository.save(record);
            orderLineSyncService.refreshAfterRemoved(record.getOrderNo());
        }
        return InvoiceInfoResponse.from(record, isOrderLinked(record));
    }

    @Transactional
    public void delete(InvoiceInfoBatchDeleteRequest request) {
        currentUserService.requireCurrentUser();
        List<Long> ids = request == null ? List.of() : request.ids();
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要删除的开票信息");
        }
        List<String> affectedOrderNos = new ArrayList<>();
        for (Long id : ids) {
            InvoiceInfo record = requireRecord(id);
            affectedOrderNos.add(record.getOrderNo());
            repository.delete(record);
        }
        repository.flush();
        affectedOrderNos.stream()
                .map(this::normalize)
                .filter(orderNo -> !orderNo.isEmpty())
                .distinct()
                .forEach(orderLineSyncService::refreshAfterRemoved);
    }

    @Transactional(readOnly = true)
    public byte[] export(
            String orderNo,
            String productId,
            String productName,
            String status,
            LocalDate recordDateFrom,
            LocalDate recordDateTo,
            String advancedConditions,
            List<Long> ids
    ) throws IOException {
        currentUserService.requireCurrentUser();
        List<InvoiceInfo> records = resolveExportRecords(orderNo, productId, productName, status, recordDateFrom, recordDateTo, advancedConditions, ids);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("开票信息");
            Row header = sheet.createRow(0);
            List<String> headers = InvoiceInfoColumns.EXPORT_HEADERS;
            for (int i = 0; i < headers.size(); i++) {
                header.createCell(i).setCellValue(headers.get(i));
            }
            int rowIndex = 1;
            for (InvoiceInfo record : records) {
                Row row = sheet.createRow(rowIndex++);
                writeExportRow(row, record, isOrderLinked(record));
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private List<InvoiceInfo> resolveExportRecords(
            String orderNo,
            String productId,
            String productName,
            String status,
            LocalDate recordDateFrom,
            LocalDate recordDateTo,
            String advancedConditions,
            List<Long> ids
    ) {
        if (ids != null && !ids.isEmpty()) {
            return repository.findAllById(ids).stream()
                    .sorted(Comparator.comparing(InvoiceInfo::getRecordDate, Comparator.nullsLast(Comparator.reverseOrder()))
                            .thenComparing(InvoiceInfo::getId, Comparator.reverseOrder()))
                    .toList();
        }
        return filterByStatus(filterByAdvancedConditions(repository.searchAll(
                normalize(orderNo),
                normalize(productId),
                normalize(productName),
                startOfDay(recordDateFrom),
                nextDayStart(recordDateTo)
        ), parseAdvancedConditions(advancedConditions)), normalize(status));
    }

    private List<InvoiceInfoAdvancedCondition> parseAdvancedConditions(String raw) {
        String normalized = normalize(raw);
        if (normalized.isEmpty()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(normalized, new TypeReference<List<InvoiceInfoAdvancedCondition>>() {})
                    .stream()
                    .map(condition -> new InvoiceInfoAdvancedCondition(
                            normalize(condition.field()),
                            normalize(condition.value())
                    ))
                    .filter(condition -> !condition.field().isEmpty() && !condition.value().isEmpty())
                    .toList();
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("高级查询条件格式无效");
        }
    }

    private List<InvoiceInfo> filterByAdvancedConditions(
            List<InvoiceInfo> records,
            List<InvoiceInfoAdvancedCondition> conditions
    ) {
        if (conditions == null || conditions.isEmpty()) {
            return records;
        }
        return records.stream()
                .filter(record -> conditions.stream().allMatch(condition -> matchesAdvancedCondition(record, condition)))
                .toList();
    }

    private List<InvoiceInfo> filterByStatus(List<InvoiceInfo> records, String status) {
        String normalizedStatus = normalize(status);
        if (normalizedStatus.isEmpty()) {
            return records;
        }
        return records.stream()
                .filter(record -> InvoiceInfoStatusSupport.resolve(record, isOrderLinked(record)).name().equals(normalizedStatus))
                .toList();
    }

    private boolean matchesAdvancedCondition(InvoiceInfo record, InvoiceInfoAdvancedCondition condition) {
        if (isAdvancedDateField(condition.field())) {
            return matchesAdvancedDateCondition(record, condition);
        }
        String fieldValue = advancedFieldValue(record, condition.field());
        if ("status".equals(condition.field())) {
            return fieldValue.equals(condition.value());
        }
        return fieldValue.toLowerCase().contains(condition.value().toLowerCase());
    }

    private boolean isAdvancedDateField(String field) {
        return "invoiceDate".equals(field)
                || "recordDate".equals(field)
                || "updatedAt".equals(field);
    }

    private boolean matchesAdvancedDateCondition(InvoiceInfo record, InvoiceInfoAdvancedCondition condition) {
        DateRange range = parseAdvancedDateRange(condition.value());
        LocalDate date = switch (condition.field()) {
            case "invoiceDate" -> record.getInvoiceDate();
            case "recordDate" -> record.getRecordDate() == null ? null : record.getRecordDate().toLocalDate();
            case "updatedAt" -> record.getUpdatedAt() == null ? null : record.getUpdatedAt().toLocalDate();
            default -> null;
        };
        if (date == null) {
            return false;
        }
        boolean afterStart = range.from() == null || !date.isBefore(range.from());
        boolean beforeEnd = range.to() == null || !date.isAfter(range.to());
        return afterStart && beforeEnd;
    }

    private DateRange parseAdvancedDateRange(String raw) {
        String value = normalize(raw);
        if (value.isEmpty()) {
            return new DateRange(null, null);
        }
        String[] parts = value.split("~", -1);
        if (parts.length == 1) {
            LocalDate date = LocalDate.parse(normalize(parts[0]));
            return new DateRange(date, date);
        }
        LocalDate from = normalize(parts[0]).isEmpty() ? null : LocalDate.parse(normalize(parts[0]));
        LocalDate to = normalize(parts[1]).isEmpty() ? null : LocalDate.parse(normalize(parts[1]));
        return new DateRange(from, to);
    }

    private String advancedFieldValue(InvoiceInfo record, String field) {
        Object value = switch (field) {
            case "id" -> record.getId();
            case "orderNo" -> record.getOrderNo();
            case "productId" -> record.getProductId();
            case "productName" -> record.getProductName();
            case "brand" -> record.getBrand();
            case "model" -> record.getModel();
            case "quantity" -> record.getQuantity();
            case "unit" -> record.getUnit();
            case "salesPrice" -> record.getSalesPrice();
            case "salesPriceTaxInclusive" -> record.getSalesPriceTaxInclusive();
            case "salesAmount" -> record.getSalesAmount();
            case "salesAmountTaxInclusive" -> record.getSalesAmountTaxInclusive();
            case "taxRate" -> record.getTaxRate();
            case "status" -> InvoiceInfoStatusSupport.resolve(record, isOrderLinked(record)).name();
            case "createdBy" -> record.getCreatedBy();
            default -> throw new IllegalArgumentException("不支持的高级查询字段：" + field);
        };
        return Objects.toString(value, "");
    }

    private record InvoiceInfoAdvancedCondition(String field, String value) {
    }

    private record DateRange(LocalDate from, LocalDate to) {
    }

    private void writeExportRow(Row row, InvoiceInfo record, boolean orderLinked) {
        int col = 0;
        row.createCell(col++).setCellValue(record.getOrderNo());
        row.createCell(col++).setCellValue(record.getProductId());
        row.createCell(col++).setCellValue(record.getProductName());
        row.createCell(col++).setCellValue(record.getBrand());
        row.createCell(col++).setCellValue(record.getModel());
        setDecimal(row, col++, record.getQuantity());
        row.createCell(col++).setCellValue(record.getUnit());
        setDecimal(row, col++, record.getSalesPrice());
        setDecimal(row, col++, record.getSalesPriceTaxInclusive());
        setDecimal(row, col++, record.getSalesAmount());
        setDecimal(row, col++, record.getSalesAmountTaxInclusive());
        setDate(row, col++, record.getInvoiceDate());
        row.createCell(col++).setCellValue(InvoiceInfoStatusSupport.resolve(record, orderLinked).getLabel());
        setDateTime(row, col++, record.getRecordDate());
        setDateTime(row, col, record.getUpdatedAt());
    }

    private void setDate(Row row, int col, LocalDate date) {
        if (date != null) {
            row.createCell(col).setCellValue(date.format(DateTimeFormatter.ISO_LOCAL_DATE));
        } else {
            row.createCell(col).setCellValue("");
        }
    }

    private void setDateTime(Row row, int col, LocalDateTime dateTime) {
        if (dateTime != null) {
            row.createCell(col).setCellValue(dateTime.format(DATE_TIME_FORMATTER));
        } else {
            row.createCell(col).setCellValue("");
        }
    }

    private void setDecimal(Row row, int col, BigDecimal value) {
        if (value != null) {
            row.createCell(col).setCellValue(value.doubleValue());
        } else {
            row.createCell(col).setCellValue("");
        }
    }

    private InvoiceInfo requireRecord(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("开票信息不存在"));
    }

    private void validateRequest(InvoiceInfoRequest request) {
        if (request == null || request.productName() == null || request.productName().isBlank()) {
            throw new IllegalArgumentException("商品名称不能为空");
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private LocalDateTime startOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay();
    }

    private LocalDateTime nextDayStart(LocalDate date) {
        return date == null ? null : date.plusDays(1).atStartOfDay();
    }

    private boolean isOrderLinked(InvoiceInfo record) {
        String orderNo = normalize(record == null ? "" : record.getOrderNo());
        return !orderNo.isEmpty() && !orderLineRepository.findByInvoiceOrderNo(orderNo).isEmpty();
    }
}
