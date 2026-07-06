package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.ImportDateParser;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.customer.Customer;
import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.customer.CustomerStatus;
import com.jieyue.ordercommission.importbatch.ImportBatch;
import com.jieyue.ordercommission.importbatch.ImportBatchRepository;
import com.jieyue.ordercommission.importbatch.ImportBatchResponse;
import com.jieyue.ordercommission.importbatch.ImportBatchType;
import com.jieyue.ordercommission.importbatch.ImportError;
import com.jieyue.ordercommission.importbatch.ImportErrorRepository;
import com.jieyue.ordercommission.importbatch.ImportErrorResponse;
import com.jieyue.ordercommission.importbatch.ImportErrorTexts;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfo;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoRepository;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoStatusSupport;
import com.jieyue.ordercommission.pricing.PricingService;
import com.jieyue.ordercommission.sku.SkuCommissionFields;
import com.jieyue.ordercommission.sku.SkuCommissionRate;
import com.jieyue.ordercommission.sku.SkuCommissionRateRepository;
import com.jieyue.ordercommission.sku.SkuCommissionRateResponse;
import com.jieyue.ordercommission.sku.SkuMatchRequest;
import com.jieyue.ordercommission.sku.SkuMatchResponse;
import com.jieyue.ordercommission.sku.SkuService;
import com.jieyue.ordercommission.supplier.Supplier;
import com.jieyue.ordercommission.supplier.SupplierRepository;
import com.jieyue.ordercommission.user.UserAccount;
import com.jieyue.ordercommission.user.UserRole;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Row;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Service
public class OrderService {

    private static final String ENTITY_ORDER_LINE = OperationLogSupport.ENTITY_ORDER_LINE;
    private static final Set<UserRole> SENSITIVE_ROLES = EnumSet.of(UserRole.ADMIN, UserRole.SALES_LEAD);

    private static final Map<OrderLineStatus, Map<OrderLineStatus, Set<UserRole>>> ALLOWED_TRANSITIONS = Map.of(
            OrderLineStatus.ORDERED, Map.of(
                    OrderLineStatus.ARRIVED, EnumSet.of(UserRole.WAREHOUSE, UserRole.ADMIN),
                    OrderLineStatus.CUSTOMER_CANCELLED, EnumSet.of(UserRole.SALES, UserRole.SALES_LEAD, UserRole.ADMIN)
            ),
            OrderLineStatus.ARRIVED, Map.of(
                    OrderLineStatus.SHIPPED, EnumSet.of(UserRole.WAREHOUSE, UserRole.ADMIN),
                    OrderLineStatus.CUSTOMER_CANCELLED, EnumSet.of(UserRole.SALES, UserRole.SALES_LEAD, UserRole.ADMIN)
            )
    );

    private static final int MAX_IMPORT_ROWS = 1000;
    private static final int LENGTH_32 = 32;
    private static final int LENGTH_64 = 64;
    private static final int LENGTH_128 = 128;
    private static final int LENGTH_256 = 256;
    private static final int LENGTH_512 = 512;
    private static final List<String> STANDARD_HEADERS = OrderLineLedgerColumns.IMPORT_HEADERS;

    private final OrderLineRepository orderLineRepository;
    private final OrderGroupRepository orderGroupRepository;
    private final OperationLogService operationLogService;
    private final OrderAttachmentRepository orderAttachmentRepository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final ImportBatchRepository importBatchRepository;
    private final ImportErrorRepository importErrorRepository;
    private final SkuService skuService;
    private final SkuCommissionRateRepository skuCommissionRateRepository;
    private final PricingService pricingService;
    private final CurrentUserService currentUserService;
    private final InvoiceInfoRepository invoiceInfoRepository;
    private final ObjectMapper objectMapper;
    private final Path uploadDir;
    private final long maxAttachmentSize;

    public OrderService(
            OrderLineRepository orderLineRepository,
            OrderGroupRepository orderGroupRepository,
            OperationLogService operationLogService,
            OrderAttachmentRepository orderAttachmentRepository,
            CustomerRepository customerRepository,
            SupplierRepository supplierRepository,
            ImportBatchRepository importBatchRepository,
            ImportErrorRepository importErrorRepository,
            SkuService skuService,
            SkuCommissionRateRepository skuCommissionRateRepository,
            PricingService pricingService,
            CurrentUserService currentUserService,
            InvoiceInfoRepository invoiceInfoRepository,
            ObjectMapper objectMapper,
            @Value("${jieyue.upload-dir:./uploads}") String uploadDir,
            @Value("${jieyue.max-attachment-size:10485760}") long maxAttachmentSize
    ) throws IOException {
        this.orderLineRepository = orderLineRepository;
        this.orderGroupRepository = orderGroupRepository;
        this.operationLogService = operationLogService;
        this.orderAttachmentRepository = orderAttachmentRepository;
        this.customerRepository = customerRepository;
        this.supplierRepository = supplierRepository;
        this.importBatchRepository = importBatchRepository;
        this.importErrorRepository = importErrorRepository;
        this.skuService = skuService;
        this.skuCommissionRateRepository = skuCommissionRateRepository;
        this.pricingService = pricingService;
        this.currentUserService = currentUserService;
        this.invoiceInfoRepository = invoiceInfoRepository;
        this.objectMapper = objectMapper;
        this.uploadDir = Path.of(uploadDir);
        this.maxAttachmentSize = maxAttachmentSize;
        Files.createDirectories(this.uploadDir);
    }

    public byte[] buildStandardTemplate() throws IOException {
        try (org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
             java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("OrderLines");
            org.apache.poi.ss.usermodel.Row header = sheet.createRow(0);
            for (int i = 0; i < STANDARD_HEADERS.size(); i++) {
                header.createCell(i).setCellValue(STANDARD_HEADERS.get(i));
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    @Transactional(readOnly = true)
    public PagedOrderLineResponse listLines(
            int page,
            int size,
            Long customerId,
            String orderNo,
            String productId,
            String productName,
            String model,
            String brand,
            OrderLineStatus status,
            LocalDate orderDateFrom,
            LocalDate orderDateTo,
            LocalDate invoiceDateFrom,
            LocalDate invoiceDateTo,
            String invoiceCompletionStatus,
            String advancedConditions
    ) {
        UserAccount user = currentUserService.requireCurrentUser();
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        OrderLineQuery query = buildQuery(
                customerId,
                orderNo,
                productId,
                productName,
                model,
                brand,
                status,
                scope,
                orderDateFrom,
                orderDateTo,
                invoiceDateFrom,
                invoiceDateTo,
                invoiceCompletionStatus
        );
        List<OrderLineAdvancedCondition> advanced = parseAdvancedConditions(advancedConditions);

        if (query.hasInvoiceCompletionFilter() || !advanced.isEmpty()) {
            List<OrderLine> lines = orderLineRepository.searchAll(
                    query.customerId(),
                    query.orderNo(),
                    query.productId(),
                    query.productName(),
                    query.model(),
                    query.brand(),
                    query.status(),
                    query.assignee(),
                    query.salesGroup(),
                    query.orderDateFrom(),
                    query.orderDateTo(),
                    query.invoiceDateFrom(),
                    query.invoiceDateTo()
            );
            Map<String, List<InvoiceInfo>> indexedInvoices = indexInvoicesForLines(lines);
            List<OrderLine> filtered = filterByInvoiceCompletionStatus(
                    lines,
                    query.invoiceCompletionStatus(),
                    indexedInvoices
            );
            filtered = filterByAdvancedConditions(filtered, advanced);
            int total = filtered.size();
            int fromIndex = Math.min(page * size, total);
            int toIndex = Math.min(fromIndex + size, total);
            List<OrderLine> pageContent = fromIndex >= total ? List.of() : filtered.subList(fromIndex, toIndex);
            int totalPages = size == 0 ? 0 : (int) Math.ceil((double) total / size);
            return new PagedOrderLineResponse(
                    toResponses(pageContent, user, indexedInvoices),
                    page,
                    size,
                    total,
                    totalPages,
                    buildStatusSummary(filtered)
            );
        }

        Page<OrderLine> result = orderLineRepository.search(
                query.customerId(),
                query.orderNo(),
                query.productId(),
                query.productName(),
                query.model(),
                query.brand(),
                query.status(),
                query.assignee(),
                query.salesGroup(),
                query.orderDateFrom(),
                query.orderDateTo(),
                query.invoiceDateFrom(),
                query.invoiceDateTo(),
                PageRequestSupport.of(page, size)
        );
        return new PagedOrderLineResponse(
                toResponses(result.getContent(), user),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                buildStatusSummary(queryLines(query, advanced))
        );
    }

    private OrderLineQuery buildQuery(
            Long customerId,
            String orderNo,
            String productId,
            String productName,
            String model,
            String brand,
            OrderLineStatus status,
            CurrentUserService.DataScope scope,
            LocalDate orderDateFrom,
            LocalDate orderDateTo,
            LocalDate invoiceDateFrom,
            LocalDate invoiceDateTo,
            String invoiceCompletionStatus
    ) {
        return new OrderLineQuery(
                customerId,
                normalize(orderNo),
                normalize(productId),
                normalize(productName),
                normalize(model),
                normalize(brand),
                status,
                scope.unrestricted() ? null : scope.assignee(),
                scope.unrestricted() ? null : scope.salesGroup(),
                orderDateFrom,
                orderDateTo,
                invoiceDateFrom,
                invoiceDateTo,
                normalize(invoiceCompletionStatus)
        );
    }

    private List<OrderLine> queryLines(OrderLineQuery query, List<OrderLineAdvancedCondition> advanced) {
        List<OrderLine> lines = orderLineRepository.searchAll(
                query.customerId(),
                query.orderNo(),
                query.productId(),
                query.productName(),
                query.model(),
                query.brand(),
                query.status(),
                query.assignee(),
                query.salesGroup(),
                query.orderDateFrom(),
                query.orderDateTo(),
                query.invoiceDateFrom(),
                query.invoiceDateTo()
        );
        if (!query.hasInvoiceCompletionFilter()) {
            return filterByAdvancedConditions(lines, advanced);
        }
        Map<String, List<InvoiceInfo>> indexedInvoices = indexInvoicesForLines(lines);
        return filterByAdvancedConditions(
                filterByInvoiceCompletionStatus(lines, query.invoiceCompletionStatus(), indexedInvoices),
                advanced
        );
    }

    private Map<String, List<InvoiceInfo>> indexInvoicesForLines(List<OrderLine> lines) {
        if (lines.isEmpty()) {
            return Map.of();
        }
        return OrderLineInvoiceCompletion.indexInvoicesByOrderNo(
                findInvoicesByOrderNos(OrderLineInvoiceCompletion.collectOrderNoVariants(lines))
        );
    }

    private List<InvoiceInfo> findInvoicesByOrderNos(Collection<String> orderNos) {
        if (orderNos == null || orderNos.isEmpty()) {
            return List.of();
        }
        return invoiceInfoRepository.findByOrderNoIn(orderNos).stream()
                .filter(InvoiceInfoStatusSupport::isActive)
                .toList();
    }

    private boolean hasActiveLinkedInvoiceInfo(OrderLine line) {
        Set<String> orderNos = OrderLineInvoiceCompletion.orderNoVariants(line);
        orderNos.remove("");
        if (orderNos.isEmpty()) {
            return false;
        }
        Map<String, List<InvoiceInfo>> indexedInvoices = OrderLineInvoiceCompletion.indexInvoicesByOrderNo(
                invoiceInfoRepository.findByOrderNoIn(orderNos)
        );
        return OrderLineInvoiceCompletion.invoicesForLine(line, indexedInvoices).stream()
                .anyMatch(InvoiceInfoStatusSupport::isActive);
    }

    private List<OrderLine> filterByInvoiceCompletionStatus(
            List<OrderLine> lines,
            String invoiceCompletionStatus,
            Map<String, List<InvoiceInfo>> indexedInvoices
    ) {
        if (lines.isEmpty()) {
            return lines;
        }
        return lines.stream()
                .filter(line -> {
                    List<InvoiceInfo> invoices = OrderLineInvoiceCompletion.invoicesForLine(line, indexedInvoices);
                    String status = OrderLineInvoiceCompletion.status(line, invoices);
                    return OrderLineInvoiceCompletion.matchesFilter(invoiceCompletionStatus, status);
                })
                .toList();
    }

    private List<OrderLineAdvancedCondition> parseAdvancedConditions(String raw) {
        String normalized = normalize(raw);
        if (normalized.isEmpty()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(normalized, new TypeReference<List<OrderLineAdvancedCondition>>() {})
                    .stream()
                    .map(condition -> new OrderLineAdvancedCondition(
                            normalize(condition.field()),
                            normalize(condition.value())
                    ))
                    .filter(condition -> !condition.field().isEmpty() && !condition.value().isEmpty())
                    .toList();
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("高级查询条件格式无效");
        }
    }

    private List<OrderLine> filterByAdvancedConditions(
            List<OrderLine> lines,
            List<OrderLineAdvancedCondition> conditions
    ) {
        if (conditions == null || conditions.isEmpty()) {
            return lines;
        }
        return lines.stream()
                .filter(line -> conditions.stream().allMatch(condition -> matchesAdvancedCondition(line, condition)))
                .toList();
    }

    private boolean matchesAdvancedCondition(OrderLine line, OrderLineAdvancedCondition condition) {
        if (isAdvancedDateField(condition.field())) {
            return matchesAdvancedDateCondition(line, condition);
        }
        String fieldValue = advancedFieldValue(line, condition.field());
        if (isAdvancedExactField(condition.field())) {
            return fieldValue.equals(condition.value());
        }
        return fieldValue.toLowerCase().contains(condition.value().toLowerCase());
    }

    private boolean isAdvancedDateField(String field) {
        return "orderDate".equals(field) || "invoiceDate".equals(field);
    }

    private boolean isAdvancedExactField(String field) {
        return "customerId".equals(field)
                || "supplierId".equals(field)
                || "salesGroup".equals(field);
    }

    private boolean matchesAdvancedDateCondition(OrderLine line, OrderLineAdvancedCondition condition) {
        LocalDate lineDate = switch (condition.field()) {
            case "orderDate" -> line.getOrderDate();
            case "invoiceDate" -> line.getInvoiceDate();
            default -> null;
        };
        if (lineDate == null) {
            return false;
        }
        DateRange range = parseAdvancedDateRange(condition.value());
        boolean afterStart = range.from() == null || !lineDate.isBefore(range.from());
        boolean beforeEnd = range.to() == null || !lineDate.isAfter(range.to());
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

    private String advancedFieldValue(OrderLine line, String field) {
        Object value = switch (field) {
            case "id" -> line.getId();
            case "orderGroupId" -> line.getOrderGroupId();
            case "customerId" -> line.getCustomerId();
            case "orderDate" -> line.getOrderDate();
            case "invoiceDate" -> line.getInvoiceDate();
            case "poNo1" -> line.getPoNo1();
            case "poNo2" -> line.getPoNo2();
            case "poNo3" -> line.getPoNo3();
            case "customerPartNo" -> line.getCustomerPartNo();
            case "productId" -> line.getProductId();
            case "skuCode" -> line.getSkuCode();
            case "productName" -> line.getProductName();
            case "model" -> line.getModel();
            case "brand" -> line.getBrand();
            case "quantity" -> line.getQuantity();
            case "unit" -> line.getUnit();
            case "salesPrice" -> line.getSalesPrice();
            case "salesAmount" -> line.getSalesAmount();
            case "salesPriceInTax" -> line.getSalesPriceInTax();
            case "salesAmountInTax" -> line.getSalesAmountInTax();
            case "costPrice" -> line.getCostPrice();
            case "costAmount" -> line.getCostAmount();
            case "costPriceInTax" -> line.getCostPriceInTax();
            case "costAmountInTax" -> line.getCostAmountInTax();
            case "grossProfit" -> line.getGrossProfit();
            case "grossProfitInTax" -> line.getGrossProfitInTax();
            case "grossProfitRate" -> grossProfitRate(line);
            case "assignee" -> line.getAssignee();
            case "status" -> line.getStatus() == null ? "" : line.getStatus().name() + " " + line.getStatus().getLabel();
            case "supplierId" -> line.getSupplierId();
            case "skuId" -> line.getSkuId();
            case "remarks" -> line.getRemarks();
            case "invoiceAmount" -> line.getInvoiceAmount();
            case "taxRate" -> line.getTaxRate();
            case "settlementStatus" -> line.getSettlementStatus() == null
                    ? ""
                    : line.getSettlementStatus().name() + " " + line.getSettlementStatus().getLabel();
            case "salesGroup" -> line.getSalesGroup();
            case "customerOrderDept" -> line.getCustomerOrderDept();
            case "customerOrderContact" -> line.getCustomerOrderContact();
            case "customerPurchaser" -> line.getCustomerPurchaser();
            case "customerDescription" -> line.getCustomerDescription();
            case "attachmentNote" -> line.getAttachmentNote();
            case "supplierContact" -> line.getSupplierContact();
            case "supplierContactInfo" -> line.getSupplierContactInfo();
            case "taxAmount" -> line.getTaxAmount();
            case "rentExpense" -> line.getRentExpense();
            case "salaryExpense" -> line.getSalaryExpense();
            case "otherExpense" -> line.getOtherExpense();
            case "netProfitExTax" -> line.getNetProfitExTax();
            case "netProfitInTax" -> line.getNetProfitInTax();
            case "netProfitRate" -> line.getNetProfitRate();
            default -> throw new IllegalArgumentException("不支持的高级查询字段：" + field);
        };
        return Objects.toString(value, "");
    }

    private BigDecimal grossProfitRate(OrderLine line) {
        if (line.getGrossProfit() == null
                || line.getSalesAmount() == null
                || BigDecimal.ZERO.compareTo(line.getSalesAmount()) == 0) {
            return null;
        }
        return line.getGrossProfit().divide(line.getSalesAmount(), 6, RoundingMode.HALF_UP);
    }

    private record OrderLineAdvancedCondition(String field, String value) {
    }

    private record DateRange(LocalDate from, LocalDate to) {
    }

    private OrderLineStatusSummary buildStatusSummary(List<OrderLine> lines) {
        return new OrderLineStatusSummary(
                lines.stream().filter(line -> line.getStatus() == OrderLineStatus.ORDERED).count(),
                lines.stream().filter(line -> line.getStatus() == OrderLineStatus.ARRIVED).count(),
                lines.stream().filter(line -> line.getStatus() == OrderLineStatus.SHIPPED).count()
        );
    }

    @Transactional(readOnly = true)
    public List<OrderLineResponse> listLinesForExport(
            Long customerId,
            String orderNo,
            String productId,
            String productName,
            String model,
            String brand,
            OrderLineStatus status,
            LocalDate orderDateFrom,
            LocalDate orderDateTo,
            LocalDate invoiceDateFrom,
            LocalDate invoiceDateTo,
            String invoiceCompletionStatus,
            String advancedConditions,
            List<Long> ids
    ) {
        UserAccount user = currentUserService.requireCurrentUser();
        if (ids != null && !ids.isEmpty()) {
            return ids.stream()
                    .distinct()
                    .map(id -> requireAccessibleLine(id, user))
                    .map(line -> toResponse(line, user))
                    .toList();
        }
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        OrderLineQuery query = buildQuery(
                customerId,
                orderNo,
                productId,
                productName,
                model,
                brand,
                status,
                scope,
                orderDateFrom,
                orderDateTo,
                invoiceDateFrom,
                invoiceDateTo,
                invoiceCompletionStatus
        );
        return queryLines(query, parseAdvancedConditions(advancedConditions)).stream().map(line -> toResponse(line, user)).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderGroupResponse> listGroups() {
        UserAccount user = currentUserService.requireCurrentUser();
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        return orderGroupRepository.findAll().stream()
                .filter(group -> matchesScope(group, scope))
                .map(this::toGroupResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderLineResponse getLine(Long id) {
        UserAccount user = currentUserService.requireCurrentUser();
        OrderLine line = requireAccessibleLine(id, user);
        return toResponse(line, user);
    }

    @Transactional
    public void deleteLines(List<Long> ids) {
        UserAccount user = currentUserService.requireCurrentUser();
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Please select order lines to delete");
        }
        Set<Long> affectedGroupIds = new HashSet<>();
        for (Long id : ids.stream().distinct().toList()) {
            OrderLine line = requireAccessibleLine(id, user);
            affectedGroupIds.add(line.getOrderGroupId());
            for (OrderAttachment attachment : orderAttachmentRepository.findByOrderLineIdOrderByUploadedAtDesc(line.getId())) {
                orderAttachmentRepository.delete(attachment);
                if (attachment.getStoragePath() != null) {
                    try {
                        Files.deleteIfExists(Path.of(attachment.getStoragePath()));
                    } catch (IOException ex) {
                        throw new IllegalStateException("Cannot delete order line with attachments");
                    }
                }
            }
            orderLineRepository.delete(line);
            operationLogService.logChange(user, ENTITY_ORDER_LINE, line.getId(), "deleted", null, "true");
        }
        orderLineRepository.flush();
        for (Long groupId : affectedGroupIds) {
            refreshOrderGroup(groupId);
        }
    }

    @Transactional
    public OrderLineResponse createLine(OrderLineCreateRequest request) {
        UserAccount user = currentUserService.requireCurrentUser();
        validateCreateRequest(request);
        Customer customer = requireActiveCustomer(request.customerId());
        validateCreateScope(request, customer, currentUserService.resolveDataScope(user));

        BigDecimal costPrice = SENSITIVE_ROLES.contains(user.getRole()) ? request.costPrice() : null;
        ParsedOrderRow row = toParsedOrderRow(request, costPrice);
        OrderLine line = persistOrderLine(customer, row, request.supplierId(), null);
        logFieldChange(line.getId(), "source", null, "manual", user);
        return toResponse(line, user);
    }

    @Transactional
    public OrderLineResponse updateLine(Long id, OrderLineUpdateRequest request) {
        UserAccount user = currentUserService.requireCurrentUser();
        OrderLine line = requireAccessibleLine(id, user);
        boolean canEditSensitiveFields = SENSITIVE_ROLES.contains(user.getRole());
        Long nextSupplierId = canEditSensitiveFields ? request.supplierId() : line.getSupplierId();
        BigDecimal nextCostPrice = canEditSensitiveFields ? request.costPrice() : line.getCostPrice();

        logFieldChange(line.getId(), "assignee", line.getAssignee(), request.assignee(), user);
        if (canEditSensitiveFields) {
            logFieldChange(line.getId(), "supplierId", valueOf(line.getSupplierId()), valueOf(nextSupplierId), user);
            logFieldChange(line.getId(), "costPrice", valueOf(line.getCostPrice()), valueOf(nextCostPrice), user);
        }
        logFieldChange(line.getId(), "unit", line.getUnit(), request.unit(), user);
        logFieldChange(line.getId(), "remarks", line.getRemarks(), request.remarks(), user);

        line.updateEditableFields(
                normalize(request.assignee()),
                nextSupplierId,
                nextCostPrice,
                normalize(request.unit()),
                normalize(request.remarks())
        );
        PricingService.AmountResult amounts = pricingService.calculate(
                line.getQuantity(),
                line.getSalesPrice(),
                line.getCostPrice(),
                line.getTaxRate()
        );
        line.updateAmounts(
                amounts.salesAmount(),
                amounts.costAmount(),
                amounts.grossProfit(),
                amounts.salesPriceInTax(),
                amounts.salesAmountInTax(),
                amounts.costPriceInTax(),
                amounts.costAmountInTax(),
                amounts.grossProfitInTax()
        );
        refreshOrderGroup(line.getOrderGroupId());
        return toResponse(line, user);
    }

    @Transactional
    public OrderLineResponse updateStatus(Long id, OrderStatusUpdateRequest request) {
        UserAccount user = currentUserService.requireCurrentUser();
        OrderLine line = requireAccessibleLine(id, user);
        validateTransition(line.getStatus(), request.status(), user.getRole());
        if (request.status() == OrderLineStatus.CUSTOMER_CANCELLED && hasActiveLinkedInvoiceInfo(line)) {
            throw new InvalidStatusTransitionException("已关联开票信息，请先取消开票信息再取消订单。");
        }
        logFieldChange(line.getId(), "status", line.getStatus().name(), request.status().name(), user);
        line.updateStatus(request.status());
        refreshOrderGroup(line.getOrderGroupId());
        return toResponse(line, user);
    }

    @Transactional(readOnly = true)
    public List<OperationLogResponse> getLogs(Long id) {
        UserAccount user = currentUserService.requireCurrentUser();
        requireAccessibleLine(id, user);
        return operationLogService.listByEntity(ENTITY_ORDER_LINE, id);
    }

    @Transactional(readOnly = true)
    public List<OrderAttachmentResponse> listAttachments(Long lineId) {
        UserAccount user = currentUserService.requireCurrentUser();
        requireAccessibleLine(lineId, user);
        return orderAttachmentRepository.findByOrderLineIdOrderByUploadedAtDesc(lineId).stream()
                .map(OrderAttachmentResponse::from)
                .toList();
    }

    @Transactional
    public OrderAttachmentResponse uploadAttachment(Long lineId, MultipartFile file) throws IOException {
        UserAccount user = currentUserService.requireCurrentUser();
        requireAccessibleLine(lineId, user);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select attachment file");
        }
        if (file.getSize() > maxAttachmentSize) {
            throw new IllegalArgumentException("闂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁炬儳缍婇弻娑樷攽閸曨偄濮夐梺绋款儐閹告悂锝炲┑瀣亗閹肩补妲呭楣冩⒒娓氣偓閳ь剛鍋涢懟顖涙櫠椤栫偞鐓曢柟杈剧秵濞兼劗绱掗崒姘毙㈡い顓滃姂瀹曠厧鈹戦崼婵嗙闂備胶鎳撻崥瀣偩椤忓牆绀夌€光偓閸曞墎绋忛梺鍛婄☉閻°劑鎮￠崘顔界厪濠㈣泛鐗嗛崝銈夋煥濞戞肖缂佽鲸甯￠獮鍥敊闂傚瓨顫曢梻浣筋嚃閸犳牠宕查弻銉⑩偓锕傚Ω閳轰胶顦ㄥ銈呭瘨閸ㄥ酣宕堕妸褍骞嶆俊鐐€栭悧妤呮嚌妤ｅ啫姹查柨婵嗘娴滄粓鏌曡箛濠冾潑婵炲牊娲熼弻鐔风暋閻楀牆娅ч梺璇″枙閸楁娊宕洪崟顖氱妞ゅ繐鍟伴懗娲⒒閸屾瑦绁版い鏇嗗嫷娈介柛婵勫劤娑撳秶鈧箍鍎遍ˇ顖滃閸ф鈷戞い鎺嗗亾缂佸鏁诲畷鎴犫偓锝庡枟閻撴洟鏌嶉埡浣告殶闁宠棄顦甸弻娑氫沪鐠囨彃顫囬梺鍝勭灱閸犳挾妲愰幒妤€顫呴柣妯虹－娴滃爼姊绘担渚劸妞ゆ垵鍟村畷鎰攽鐎ｎ亣鎽曢梺缁樻煥閸氬宕愮紒妯圭箚妞ゆ牗绻冮鐘裁归悩铏€愭慨濠冩そ楠炴牠鎮欏ù瀣壕闁圭増婢樼壕濠氭煙閹冾暢缁?MB");
        }
        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "attachment");
        String storedName = UUID.randomUUID() + "_" + originalName;
        Path target = uploadDir.resolve(storedName);
        Files.copy(file.getInputStream(), target);

        OrderAttachment attachment = orderAttachmentRepository.save(new OrderAttachment(
                lineId,
                originalName,
                file.getContentType(),
                file.getSize(),
                target.toString(),
                user.getDisplayName(),
                LocalDateTime.now()
        ));
        logFieldChange(lineId, "attachment", null, originalName, user);
        return OrderAttachmentResponse.from(attachment);
    }

    @Transactional(readOnly = true)
    public AttachmentDownload downloadAttachment(Long lineId, Long attachmentId) {
        UserAccount user = currentUserService.requireCurrentUser();
        requireAccessibleLine(lineId, user);
        OrderAttachment attachment = orderAttachmentRepository.findByIdAndOrderLineId(attachmentId, lineId)
                .orElseThrow(OrderNotFoundException::new);
        return new AttachmentDownload(attachment, Path.of(attachment.getStoragePath()));
    }

    @Transactional
    public void deleteAttachment(Long lineId, Long attachmentId) {
        UserAccount user = currentUserService.requireCurrentUser();
        requireAccessibleLine(lineId, user);
        OrderAttachment attachment = orderAttachmentRepository.findByIdAndOrderLineId(attachmentId, lineId)
                .orElseThrow(OrderNotFoundException::new);
        orderAttachmentRepository.delete(attachment);
        try {
            Files.deleteIfExists(Path.of(attachment.getStoragePath()));
        } catch (IOException ignored) {
        }
        logFieldChange(lineId, "attachment", attachment.getFileName(), null, user);
    }

    @Transactional
    public ImportBatchResponse importStandardOrders(MultipartFile file) throws IOException {
        return importOrders(file);
    }

    @Transactional
    public ImportBatchResponse importInvoices(MultipartFile file) throws IOException {
        UserAccount user = currentUserService.requireCurrentUser();
        String batchNo = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        List<ImportError> errors = new ArrayList<>();
        int success = 0;
        int fail = 0;

        try (InputStream input = file.getInputStream()) {
            OrderExcelParser.ParsedSheet parsed = OrderExcelParser.parse(input);
            Map<String, Integer> headerIndex = parsed.headerIndex();
            for (int i = 1; i <= parsed.sheet().getLastRowNum(); i++) {
                Row row = parsed.sheet().getRow(i);
                if (row == null || isBlankRow(row, headerIndex)) {
                    continue;
                }
                int rowNum = i + 1;
                try {
                    String customerName = OrderExcelParser.getCellValue(row, headerIndex, "Customer");
                    String poNo1 = OrderExcelParser.getCellValue(row, headerIndex, "PO缂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁炬儳缍婇弻鐔兼⒒鐎靛壊妲紒鐐劤濠€閬嶅箟閹间焦鍋嬮柛顐ｇ箘閻熸煡姊虹粙娆惧剰妞ゆ垵顦靛濠氭晸閻樻彃鎯為梺鍓插亝濞诧箓寮抽幒鎾村弿?");
                    String poNo2 = OrderExcelParser.getCellValue(row, headerIndex, "PO缂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁炬儳缍婇弻鐔兼⒒鐎靛壊妲紒鐐劤濠€閬嶅箟閹间焦鍋嬮柛顐ｇ箘閻熸煡姊虹粙娆惧剰妞ゆ垵顦靛濠氭晸閻樻彃鎯為梺鍓插亝濞诧箓寮抽幒鎾村弿?");
                    String poNo3 = OrderExcelParser.getCellValue(row, headerIndex, "PO缂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁炬儳缍婇弻鐔兼⒒鐎靛壊妲紒鐐劤濠€閬嶅箟閹间焦鍋嬮柛顐ｇ箘閻熸煡姊虹粙娆惧剰妞ゆ垵顦靛濠氭晸閻樻彃鎯為梺鍓插亝濞诧箓寮抽幒鎾村弿?");
                    String productId = OrderExcelParser.getCellValue(row, headerIndex, "ProductId");
                    String quantityText = OrderExcelParser.getCellValue(row, headerIndex, "Quantity");
                    String invoiceAmountText = OrderExcelParser.getCellValue(row, headerIndex, "InvoiceAmount");
                    LocalDate invoiceDate = OrderExcelParser.getRequiredDateCellValue(
                            row,
                            headerIndex,
                            "InvoiceDate",
                            "InvoiceDate"
                    );

                    if (customerName.isEmpty()) {
                        throw new IllegalArgumentException("Customer is required");
                    }
                    Customer customer = findActiveCustomer(customerName)
                            .orElseThrow(() -> new IllegalArgumentException("闂傚倸鍊搁崐椋庣矆娓氣偓楠炴牠顢曢敂钘変罕濠电姴锕ょ€氼噣銆呴崣澶岀瘈闂傚牊绋掑婵嬫煟濠靛﹤鐓愰柟渚垮妼椤啰鎷犻煫顓烆棜闂佽姘﹂～澶娒哄Ο铏规殕闁归棿绀佺粻鏍喐閺傝法鏆﹀┑鍌氭啞閸嬪嫰鏌ц箛姘兼綈婵炲牊妞藉濠氬磼濞嗘劗銈板┑鈩冦仠閸斿海鍒掗崼鐔虹懝闁逞屽墴楠炲啳顦圭€规洖宕埥澶嬫綇閵婏附鐝濋梺鑽ゅ枑缁孩鏅跺Δ鍐╂殰闁圭儤姊绘稉? " + customerName));
                    BigDecimal quantity = parseDecimal(quantityText, "Quantity");
                    BigDecimal invoiceAmount = parseDecimal(invoiceAmountText, "InvoiceAmount");

                    List<OrderLine> candidates = orderLineRepository.findInvoiceCandidates(
                            customer.getId(),
                            poNo1,
                            poNo2,
                            poNo3,
                            productId,
                            quantity,
                            List.of(OrderLineStatus.SHIPPED)
                    );
                    if (candidates.isEmpty()) {
                        throw new IllegalArgumentException("No matched order line");
                    }
                    if (candidates.size() > 1) {
                        throw new IllegalArgumentException("Multiple matched order lines");
                    }
                    OrderLine line = candidates.get(0);
                    if (line.getQuantity().compareTo(quantity) != 0) {
                        throw new IllegalArgumentException("Quantity does not match");
                    }
                    String oldInvoiceSummary = formatInvoiceSummary(line.getInvoiceDate(), line.getInvoiceAmount());
                    line.updateInvoice(invoiceDate, invoiceAmount);
                    logFieldChange(
                            line.getId(),
                            "invoice",
                            oldInvoiceSummary,
                            formatInvoiceSummary(invoiceDate, invoiceAmount),
                            user
                    );
                    refreshOrderGroup(line.getOrderGroupId());
                    success++;
                } catch (Exception ex) {
                    fail++;
                    errors.add(new ImportError(null, rowNum, "invoice", "", ImportErrorTexts.messageFrom(ex)));
                }
            }
        }

        ImportBatch batch = importBatchRepository.save(new ImportBatch(
                batchNo,
                ImportBatchType.INVOICE,
                success,
                fail,
                LocalDateTime.now()
        ));
        persistErrors(batch.getId(), errors);
        operationLogService.logImport(
                user,
                OperationLogSupport.ENTITY_IMPORT_BATCH,
                batch.getId(),
                "Invoice import " + batchNo + ": success " + success + ", fail " + fail
        );
        return toBatchResponse(batch, errors);
    }

    @Transactional(readOnly = true)
    public List<OrderLine> findVisibleOrderLines(UserAccount user) {
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        return orderLineRepository.searchAll(
                null,
                "",
                null,
                null,
                null,
                null,
                null,
                scope.unrestricted() ? null : scope.assignee(),
                scope.unrestricted() ? null : scope.salesGroup(),
                null,
                null,
                null,
                null
        );
    }

    @Transactional(readOnly = true)
    public List<OrderLine> findRecentLines(int limit) {
        UserAccount user = currentUserService.requireCurrentUser();
        return findRecentLines(limit, user);
    }

    @Transactional(readOnly = true)
    public List<OrderLine> findRecentLines(int limit, UserAccount user) {
        return findVisibleOrderLines(user).stream()
                .limit(limit)
                .toList();
    }

    @Transactional(readOnly = true)
    public long countByStatus(OrderLineStatus status, UserAccount user) {
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        if (scope.unrestricted()) {
            return orderLineRepository.countByStatus(status);
        }
        if (scope.salesGroup() != null) {
            return orderLineRepository.countByStatusAndResolvedSalesGroup(status, scope.salesGroup());
        }
        return 0;
    }

    private ImportBatchResponse importOrders(MultipartFile file) throws IOException {
        UserAccount user = currentUserService.requireCurrentUser();
        String batchNo = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        List<ImportError> errors = new ArrayList<>();
        int success = 0;
        int fail = 0;

        try (InputStream input = file.getInputStream()) {
            OrderExcelParser.ParsedSheet parsed = OrderExcelParser.parse(input);
            Map<String, Integer> headerIndex = parsed.headerIndex();
            validateImportHeader(parsed);
            Map<String, String> fieldToHeader = OrderLineLedgerColumns.buildImportFieldMapping(headerIndex);
            validateImportRowLimit(parsed, headerIndex, fieldToHeader);

            for (int i = parsed.headerRowIndex() + 1; i <= parsed.sheet().getLastRowNum(); i++) {
                Row row = parsed.sheet().getRow(i);
                if (row == null || isDataRowBlank(row, headerIndex, fieldToHeader)) {
                    continue;
                }
                int rowNum = i + 1;
                try {
                    ParsedOrderRow parsedRow = parseOrderRow(row, headerIndex, fieldToHeader);
                    createOrderLineFromImport(parsedRow, user);
                    success++;
                } catch (Exception ex) {
                    fail++;
                    errors.add(new ImportError(null, rowNum, "order", "", ImportErrorTexts.messageFrom(ex)));
                }
            }
        }

        ImportBatch batch = importBatchRepository.save(new ImportBatch(
                batchNo,
                ImportBatchType.ORDER,
                success,
                fail,
                LocalDateTime.now()
        ));
        persistErrors(batch.getId(), errors);
        operationLogService.logImport(
                user,
                OperationLogSupport.ENTITY_IMPORT_BATCH,
                batch.getId(),
                "Order import " + batchNo + ": success " + success + ", fail " + fail
        );
        return toBatchResponse(batch, errors);
    }

    private void createOrderLineFromImport(ParsedOrderRow row, UserAccount user) {
        Customer customer = findActiveCustomer(row.customerName())
                .orElseThrow(() -> new IllegalArgumentException("闂傚倸鍊搁崐鎼佸磹閹间礁纾瑰瀣捣閻棗銆掑锝呬壕濡ょ姷鍋為悧鐘汇€侀弴銏℃櫆闁芥ê顦純鏇熺節閻㈤潧孝闁挎洏鍊楅埀顒佸嚬閸ｏ綁濡撮崨鏉戠煑濠㈣泛鐬奸惁鍫ユ⒒閸屾氨澧涚紒瀣笒椤斿繐鈹戠€ｎ偆鍘藉┑鐘绘涧閿曘倝鎮￠幇鐗堢厵濞撴艾鐏濇俊鍏笺亜椤忓嫬鏆熼柟椋庡█閻擃偊顢橀悜鍡橆棥闂傚倷娴囬褍顫濋敃鍌︾稏濠㈣泛鈯曢崫鍕庣喖鎼圭憴鍕暦闂備礁缍婂Λ璺ㄧ矆娴ｈ櫣涓嶉柡宥庡亝閸犳劙鏌￠崒婵囩《闁哄棴绠戦埞鎴﹀磼濮橆厼鏆堥梺绋款儏鐎氫即寮昏缁犳稑顫濋崗鑲╃Х婵犵數鍋涢悧濠傤渻閽樺娼栧┑鐘宠壘绾惧吋绻涢崱妯哄闁靛牊婢橀埞鎴﹀焺閸愶缚绮婚梺鍛婃煥濞寸兘宕氶幒妤€閱囬柣鏃囨閹虫繈姊洪柅鐐茶嫰婢у瓨顨ラ悙鎻掓殺妞わ箑婀遍埀顒冾潐濞叉牕鐣烽鍕叀濠㈣泛顑嗙紞鍥煏婵犲繘妾柣婵囩箞濮婃椽鎳￠妶鍛€剧紓渚囧枛鐎涒晠寮茬捄浣曟棃宕橀埡鍌涱唶闂備礁婀遍崕銈咁潖缂佹鈻? " + row.customerName()));
        OrderLine line = persistOrderLine(customer, row, null, findImportOverwriteTarget(row).orElse(null));
        logFieldChange(line.getId(), "source", null, "import", user);
    }

    private OrderLine persistOrderLine(
            Customer customer,
            ParsedOrderRow row,
            Long preferredSupplierId,
            OrderLine overwriteTarget
    ) {
        Long supplierId = preferredSupplierId;
        if (supplierId == null && !row.supplierName().isEmpty()) {
            supplierId = supplierRepository.findAll().stream()
                    .filter(s -> s.getSupplierName().equals(row.supplierName()))
                    .map(Supplier::getId)
                    .findFirst()
                    .orElse(null);
        }

        Long skuId = null;
        String productName = row.productName();
        String model = row.model();
        String brand = row.brand();
        String unit = row.unit();
        BigDecimal costPrice = row.costPrice();
        BigDecimal salesPrice = row.salesPrice();
        String assignee = row.assignee().isEmpty() ? customer.getOrderer() : row.assignee();
        String skuCode = emptyToNull(row.skuCode());
        String productId = emptyToNull(row.productId());
        if (productId == null && skuCode != null) {
            productId = skuCode;
        }
        if (skuCode == null && productId != null) {
            skuCode = productId;
        }

        if (productId != null || !row.customerPartNo().isEmpty()) {
            SkuMatchResponse match = skuService.match(new SkuMatchRequest(
                    productId != null ? productId : "",
                    row.customerPartNo()
            ));
            if (match.matched() && match.sku() != null) {
                skuId = match.sku().id();
                if (productName.isEmpty()) {
                    productName = match.sku().productName();
                }
                if (model.isEmpty()) {
                    model = match.sku().model();
                }
                if (brand.isEmpty()) {
                    brand = match.sku().brand();
                }
                if (unit.isEmpty()) {
                    unit = match.sku().unit();
                }
                if (assignee.isEmpty()) {
                    assignee = match.sku().commissionPersonnel();
                }
                if (skuCode == null) {
                    skuCode = match.sku().productId();
                }
                if (productId == null) {
                    productId = match.sku().productId();
                }
            }
        }

        if (productName.isEmpty()) {
            throw new IllegalArgumentException("Product name is required");
        }

        PricingService.AmountResult amounts = pricingService.calculate(
                row.quantity(),
                salesPrice,
                costPrice,
                PricingService.DEFAULT_TAX_RATE
        );
        OrderLineStatus status = parseStatus(row.statusText());
        String salesGroup = row.salesGroup();
        String groupAssignee = assignee;
        LocalDate invoiceDate = resolveInvoiceDateFromInvoiceInfo(row.poNo1(), row.poNo2());

        validateOrderLineLengths(row, productName, model, brand, unit, groupAssignee, salesGroup, skuCode, productId);

        OrderGroup group = orderGroupRepository
                .findByCustomerIdAndOrderDateAndAssigneeAndSalesGroup(
                        customer.getId(), row.orderDate(), groupAssignee, salesGroup
                )
                .orElseGet(() -> orderGroupRepository.save(new OrderGroup(
                        customer.getId(),
                        row.orderDate(),
                        groupAssignee,
                        salesGroup,
                        0,
                        BigDecimal.ZERO,
                        ""
                )));

        Long previousGroupId = overwriteTarget == null ? null : overwriteTarget.getOrderGroupId();
        OrderLine line;
        if (overwriteTarget == null) {
            line = orderLineRepository.save(new OrderLine(
                    group.getId(),
                    customer.getId(),
                    row.orderDate(),
                    emptyToNull(row.poNo1()),
                    emptyToNull(row.poNo2()),
                    emptyToNull(row.poNo3()),
                    emptyToNull(row.customerPartNo()),
                    productId,
                    productName,
                    emptyToNull(model),
                    emptyToNull(brand),
                    row.quantity(),
                    emptyToNull(unit),
                    salesPrice,
                    costPrice,
                    amounts.salesAmount(),
                    amounts.costAmount(),
                    amounts.grossProfit(),
                    groupAssignee,
                    status,
                    supplierId,
                    skuId,
                    emptyToNull(row.remarks()),
                    PricingService.DEFAULT_TAX_RATE,
                    SettlementStatus.UNSETTLED,
                    salesGroup
            ));
        } else {
            line = overwriteTarget;
            line.replaceImportedFields(
                    group.getId(),
                    customer.getId(),
                    row.orderDate(),
                    emptyToNull(row.poNo1()),
                    emptyToNull(row.poNo2()),
                    emptyToNull(row.poNo3()),
                    emptyToNull(row.customerPartNo()),
                    productId,
                    productName,
                    emptyToNull(model),
                    emptyToNull(brand),
                    row.quantity(),
                    emptyToNull(unit),
                    salesPrice,
                    costPrice,
                    amounts.salesAmount(),
                    amounts.costAmount(),
                    amounts.grossProfit(),
                    groupAssignee,
                    status,
                    supplierId,
                    skuId,
                    emptyToNull(row.remarks()),
                    salesGroup
            );
        }
        line.applyLedgerFields(
                invoiceDate,
                salesGroup,
                emptyToNull(row.customerOrderDept()),
                emptyToNull(row.customerOrderContact()),
                emptyToNull(row.customerPurchaser()),
                emptyToNull(row.customerDescription()),
                skuCode,
                amounts.salesPriceInTax(),
                amounts.salesAmountInTax(),
                amounts.costPriceInTax(),
                amounts.costAmountInTax(),
                emptyToNull(row.attachmentNote()),
                emptyToNull(row.supplierContact()),
                emptyToNull(row.supplierContactInfo()),
                row.taxAmount(),
                row.rentExpense(),
                row.salaryExpense(),
                row.otherExpense(),
                row.netProfitExTax(),
                row.netProfitInTax(),
                row.netProfitRate()
        );
        line.updateAmounts(
                amounts.salesAmount(),
                amounts.costAmount(),
                amounts.grossProfit(),
                amounts.salesPriceInTax(),
                amounts.salesAmountInTax(),
                amounts.costPriceInTax(),
                amounts.costAmountInTax(),
                amounts.grossProfitInTax()
        );
        orderLineRepository.save(line);
        if (previousGroupId != null && !previousGroupId.equals(group.getId())) {
            refreshOrderGroup(previousGroupId);
        }
        refreshOrderGroup(group.getId());
        return line;
    }

    private Optional<OrderLine> findImportOverwriteTarget(ParsedOrderRow row) {
        String poNo1 = normalize(row.poNo1());
        String poNo2 = normalize(row.poNo2());
        String poNo3 = normalize(row.poNo3());
        if (poNo1.isEmpty() && poNo2.isEmpty() && poNo3.isEmpty()) {
            return Optional.empty();
        }
        List<OrderLine> matches = orderLineRepository.findByExactPoNumbers(poNo1, poNo2, poNo3);
        if (matches.size() > 1) {
            throw new IllegalArgumentException("PO numbers match multiple order lines");
        }
        return matches.stream().findFirst();
    }

    private LocalDate resolveInvoiceDateFromInvoiceInfo(String poNo1, String poNo2) {
        String orderNo = normalize(poNo1) + normalize(poNo2);
        if (orderNo.isEmpty()) {
            return null;
        }
        return invoiceInfoRepository.findByOrderNo(orderNo).stream()
                .filter(InvoiceInfoStatusSupport::isActive)
                .max(java.util.Comparator
                        .comparing(InvoiceInfo::getInvoiceDate, java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder()))
                        .thenComparing(InvoiceInfo::getId, java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder())))
                .map(this::invoiceDateOf)
                .orElse(null);
    }

    private LocalDate invoiceDateOf(InvoiceInfo invoiceInfo) {
        return invoiceInfo.getInvoiceDate();
    }

    private void validateCreateRequest(OrderLineCreateRequest request) {
        if (request.customerId() == null) {
            throw new IllegalArgumentException("Customer is required");
        }
        if (request.orderDate() == null) {
            throw new IllegalArgumentException("Order date is required");
        }
        if (normalize(request.salesGroup()).isEmpty()) {
            throw new IllegalArgumentException("Sales group is required");
        }
        if (normalize(request.poNo1()).isEmpty()
                && normalize(request.poNo2()).isEmpty()
                && normalize(request.poNo3()).isEmpty()) {
            throw new IllegalArgumentException("At least one PO number is required");
        }
        if (request.quantity() == null || request.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("闂傚倸鍊搁崐鎼佸磹瀹勬噴褰掑炊瑜忛弳锕傛煕椤垵浜濋柛娆忕箻閺岀喖骞嗛弶鍟冩捇鏌嶉柨瀣拻闁逞屽墮缁犲秹宕曢柆宓ュ洭顢涢悙鎻掔€梺绋跨灱閸嬬偤鎮￠悢鍏肩厽闁哄啫鍋嗛悞鐐亜閵夈儺鍎旈柡宀嬬節瀹曢亶顢橀悩鍨闂備礁鎼惌澶岀礊娴ｅ壊鍤曟い鏇楀亾鐎规洘甯掗～婵嬵敄鐠恒劌绗￠梻鍌氬€风粈渚€骞栭锔绘晞闁告洦鍘鹃惌鍡椼€掑锝呬壕濠电姭鍋撳〒姘ｅ亾婵﹨娅ｇ划娆戞崉閵娧屽敹闂備礁鎲￠懝楣冾敄閸モ晜顫曢柣鎰惈缁狅綁鏌ｉ幇顔芥毄妞ゆ梹娲熷娲川婵犱胶绻侀梺绋款儏鐎氫即宕洪埀顒併亜閹哄秷鍏岀紒鐘靛仱閺岀喖顢氶崱娆戠槇濡炪們鍨哄ú鐔煎极閸愵喖鐒垫い鎺戝閸婂嘲鈹戦悩鎻掝仾闁哥姵鍔欓獮鏍庨鈧俊濂告煕濮橆剛绉洪柡灞剧洴婵＄兘顢欓悡搴浇闂備胶绮幐鍝ユ崲濮椻偓瀵鈽夐姀鐘靛姶闂佸憡鍔楅崑鎾绘偩閼测晝纾藉ù锝呮惈闉嬮柣蹇撶箲閻熲晠宕洪埀顒併亜閹哄棗浜鹃梺璇茬箲閼归箖鈥﹂崹顔ョ喓浜搁弽褌澹曞┑顔筋焽閸樠囨倶閿曞倹瀵犳繝闈涱儏缁狙囨煕椤愶絿顣叉繛鍛川閻?");
        }
        String productId = normalize(request.productId());
        String skuCode = normalize(request.skuCode());
        String customerPartNo = normalize(request.customerPartNo());
        if (productId.isEmpty() && skuCode.isEmpty() && customerPartNo.isEmpty()) {
            throw new IllegalArgumentException("Please select SKU");
        }
        SkuMatchResponse match = skuService.match(new SkuMatchRequest(
                productId.isEmpty() ? skuCode : productId,
                customerPartNo
        ));
        if (!match.matched() || match.sku() == null) {
            throw new IllegalArgumentException("SKU not matched");
        }
    }

    private Customer requireActiveCustomer(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new IllegalArgumentException("Customer is inactive");
        }
        return customer;
    }

    private void validateCreateScope(
            OrderLineCreateRequest request,
            Customer customer,
            CurrentUserService.DataScope scope
    ) {
        if (scope.unrestricted()) {
            return;
        }
        String salesGroup = normalize(request.salesGroup());
        if (scope.salesGroup() != null && !scope.salesGroup().equals(salesGroup)) {
            throw new OrderAccessDeniedException("No permission for other sales group");
        }
    }

    private ParsedOrderRow toParsedOrderRow(OrderLineCreateRequest request, BigDecimal costPrice) {
        return new ParsedOrderRow(
                "",
                request.orderDate(),
                request.invoiceDate() != null ? request.invoiceDate().toString() : "",
                normalize(request.salesGroup()),
                normalize(request.customerOrderDept()),
                normalize(request.customerOrderContact()),
                normalize(request.customerPurchaser()),
                normalize(request.poNo1()),
                normalize(request.poNo2()),
                normalize(request.poNo3()),
                normalize(request.customerPartNo()),
                normalize(request.productId()),
                normalize(request.skuCode()),
                normalize(request.customerDescription()),
                normalize(request.productName()),
                normalize(request.model()),
                normalize(request.brand()),
                request.quantity(),
                normalize(request.unit()),
                request.salesPrice(),
                null,
                null,
                null,
                normalize(request.assignee()),
                normalize(request.status()),
                costPrice,
                null,
                null,
                null,
                normalize(request.attachmentNote()),
                "",
                "",
                "",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                normalize(request.remarks())
        );
    }

    private LocalDate parseOptionalDate(String text, String field) {
        return ImportDateParser.parseOptional(text, field);
    }

    private void refreshOrderGroup(Long groupId) {
        List<OrderLine> lines = orderLineRepository.findByOrderGroupId(groupId);
        OrderGroup group = orderGroupRepository.findById(groupId).orElseThrow();
        group.updateSummary(
                lines.size(),
                OrderGroupSummaryHelper.totalSalesAmount(lines),
                OrderGroupSummaryHelper.summarize(lines)
        );
    }

    private Map<String, String> buildFieldMapping(Map<String, Integer> headerIndex) {
        return OrderLineLedgerColumns.buildFieldMapping(headerIndex);
    }

    private void validateImportHeader(OrderExcelParser.ParsedSheet parsed) {
        if (parsed.headerRowIndex() != 0) {
            throw new IllegalArgumentException("Order import header row must be first row");
        }
        Row headerRow = parsed.sheet().getRow(0);
        for (int i = 0; i < STANDARD_HEADERS.size(); i++) {
            String expected = OrderExcelParser.normalizeHeader(STANDARD_HEADERS.get(i));
            String actual = OrderExcelParser.normalizeHeader(OrderExcelParser.getCellValue(headerRow, i));
            if (!expected.equals(actual)) {
                throw new IllegalArgumentException("Order import header mismatch at column " + (i + 1) + ": " + STANDARD_HEADERS.get(i));
            }
        }
    }

    private void validateImportRowLimit(
            OrderExcelParser.ParsedSheet parsed,
            Map<String, Integer> headerIndex,
            Map<String, String> fieldToHeader
    ) {
        int dataRows = 0;
        for (int i = parsed.headerRowIndex() + 1; i <= parsed.sheet().getLastRowNum(); i++) {
            Row row = parsed.sheet().getRow(i);
            if (row == null || isDataRowBlank(row, headerIndex, fieldToHeader)) {
                continue;
            }
            dataRows++;
            if (dataRows > MAX_IMPORT_ROWS) {
                throw new IllegalArgumentException("Order import max rows: " + MAX_IMPORT_ROWS);
            }
        }
    }

    private ParsedOrderRow parseOrderRow(Row row, Map<String, Integer> headerIndex, Map<String, String> fieldToHeader) {
        String customerName = valueForField(row, headerIndex, fieldToHeader, "customer");
        if (customerName.isEmpty()) {
            throw new IllegalArgumentException("Customer is required");
        }
        LocalDate orderDate = OrderExcelParser.getMappedRequiredDate(
                row,
                headerIndex,
                fieldToHeader,
                "orderDate",
                "OrderDate"
        );
        LocalDate invoiceDate = OrderExcelParser.getMappedOptionalDate(
                row,
                headerIndex,
                fieldToHeader,
                "invoiceDate",
                "InvoiceDate"
        );
        return new ParsedOrderRow(
                customerName,
                orderDate,
                invoiceDate == null ? "" : invoiceDate.toString(),
                valueForField(row, headerIndex, fieldToHeader, "salesGroup"),
                valueForField(row, headerIndex, fieldToHeader, "customerOrderDept"),
                valueForField(row, headerIndex, fieldToHeader, "customerOrderContact"),
                valueForField(row, headerIndex, fieldToHeader, "customerPurchaser"),
                valueForField(row, headerIndex, fieldToHeader, "poNo1"),
                valueForField(row, headerIndex, fieldToHeader, "poNo2"),
                valueForField(row, headerIndex, fieldToHeader, "poNo3"),
                valueForField(row, headerIndex, fieldToHeader, "customerPartNo"),
                valueForField(row, headerIndex, fieldToHeader, "productId"),
                valueForField(row, headerIndex, fieldToHeader, "skuCode"),
                valueForField(row, headerIndex, fieldToHeader, "customerDescription"),
                valueForField(row, headerIndex, fieldToHeader, "productName"),
                valueForField(row, headerIndex, fieldToHeader, "model"),
                valueForField(row, headerIndex, fieldToHeader, "brand"),
                parseDecimal(valueForField(row, headerIndex, fieldToHeader, "quantity"), "Quantity"),
                valueForField(row, headerIndex, fieldToHeader, "unit"),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "salesPrice")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "salesAmount")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "salesPriceInTax")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "salesAmountInTax")),
                valueForField(row, headerIndex, fieldToHeader, "assignee"),
                valueForField(row, headerIndex, fieldToHeader, "status"),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "costPrice")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "costAmount")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "costPriceInTax")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "costAmountInTax")),
                valueForField(row, headerIndex, fieldToHeader, "attachmentNote"),
                valueForField(row, headerIndex, fieldToHeader, "supplier"),
                valueForField(row, headerIndex, fieldToHeader, "supplierContact"),
                valueForField(row, headerIndex, fieldToHeader, "supplierContactInfo"),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "grossProfit")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "grossProfitInTax")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "taxAmount")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "rentExpense")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "salaryExpense")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "otherExpense")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "netProfitExTax")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "netProfitInTax")),
                parseOptionalDecimal(valueForField(row, headerIndex, fieldToHeader, "netProfitRate")),
                valueForField(row, headerIndex, fieldToHeader, "remarks")
        );
    }

    private String valueForField(Row row, Map<String, Integer> headerIndex, Map<String, String> fieldToHeader, String field) {
        if (fieldToHeader.containsKey(field)) {
            return OrderExcelParser.getMappedValue(row, headerIndex, fieldToHeader, field);
        }
        return "";
    }

    private OrderLineResponse toResponse(OrderLine line, UserAccount user) {
        return toResponse(line, user, orderAttachmentRepository.countByOrderLineId(line.getId()), null);
    }

    private List<OrderLineResponse> toResponses(List<OrderLine> lines, UserAccount user) {
        return toResponses(lines, user, null);
    }

    private List<OrderLineResponse> toResponses(
            List<OrderLine> lines,
            UserAccount user,
            Map<String, List<InvoiceInfo>> indexedInvoices
    ) {
        Map<Long, Long> attachmentCounts = attachmentCountsForLines(lines);
        return lines.stream()
                .map(line -> toResponse(
                        line,
                        user,
                        attachmentCounts.getOrDefault(line.getId(), 0L),
                        indexedInvoices
                ))
                .toList();
    }

    private Map<Long, Long> attachmentCountsForLines(List<OrderLine> lines) {
        if (lines.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : orderAttachmentRepository.countByOrderLineIds(
                lines.stream().map(OrderLine::getId).toList()
        )) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    private OrderLineResponse toResponse(
            OrderLine line,
            UserAccount user,
            long attachmentCount,
            Map<String, List<InvoiceInfo>> indexedInvoices
    ) {
        boolean showSensitive = SENSITIVE_ROLES.contains(user.getRole());
        String customerName = "";
        String customerContactAddress = "";
        String customerContactPerson = "";
        Customer customer = customerRepository.findById(line.getCustomerId()).orElse(null);
        if (customer != null) {
            customerName = customer.getCustomerName();
            customerContactAddress = customer.getContactAddress();
            customerContactPerson = customer.getContactPerson();
        }
        String supplierName = "";
        if (line.getSupplierId() != null) {
            supplierName = supplierRepository.findById(line.getSupplierId())
                    .map(Supplier::getSupplierName)
                    .orElse("");
        }

        BigDecimal salesPriceInTax = line.getSalesPriceInTax();
        if (salesPriceInTax == null && line.getSalesPrice() != null) {
            salesPriceInTax = pricingService.taxInclusiveUnitPrice(line.getSalesPrice(), line.getTaxRate());
        }
        BigDecimal salesAmountInTax = line.getSalesAmountInTax();
        if (salesAmountInTax == null && line.getSalesAmount() != null) {
            salesAmountInTax = pricingService.taxInclusiveAmount(line.getSalesAmount(), line.getTaxRate());
        }
        BigDecimal costPriceInTax = showSensitive ? line.getCostPriceInTax() : null;
        if (showSensitive && costPriceInTax == null && line.getCostPrice() != null) {
            costPriceInTax = pricingService.taxInclusiveUnitPrice(line.getCostPrice(), line.getTaxRate());
        }
        BigDecimal costAmountInTax = showSensitive ? line.getCostAmountInTax() : null;
        if (showSensitive && costAmountInTax == null && line.getCostAmount() != null) {
            costAmountInTax = pricingService.taxInclusiveAmount(line.getCostAmount(), line.getTaxRate());
        }
        BigDecimal grossProfitInTax = showSensitive ? line.getGrossProfitInTax() : null;
        if (showSensitive && grossProfitInTax == null && line.getGrossProfit() != null) {
            grossProfitInTax = pricingService.taxInclusiveAmount(line.getGrossProfit(), line.getTaxRate());
        }
        BigDecimal grossProfitRate = null;
        if (showSensitive && line.getSalesAmount() != null
                && line.getSalesAmount().compareTo(BigDecimal.ZERO) > 0
                && line.getGrossProfit() != null) {
            grossProfitRate = line.getGrossProfit()
                    .divide(line.getSalesAmount(), 4, RoundingMode.HALF_UP);
        }

        List<SkuCommissionRate> commissionRates = line.getSkuId() == null
                ? List.of()
                : skuCommissionRateRepository.findBySkuIdOrderBySortOrderAsc(line.getSkuId());
        BigDecimal salesCommission1 = showSensitive
                ? SkuCommissionFields.rateFrom(commissionRates, SkuCommissionFields.LABEL_A)
                : null;
        BigDecimal salesCommission2 = showSensitive
                ? SkuCommissionFields.rateFrom(commissionRates, SkuCommissionFields.LABEL_B)
                : null;
        BigDecimal salesCommission3 = showSensitive
                ? SkuCommissionFields.rateFrom(commissionRates, SkuCommissionFields.LABEL_C)
                : null;
        BigDecimal salesCommission4 = showSensitive
                ? SkuCommissionFields.rateFrom(commissionRates, SkuCommissionFields.LABEL_D)
                : null;
        BigDecimal salesCommission5 = showSensitive
                ? SkuCommissionFields.rateFrom(commissionRates, SkuCommissionFields.LABEL_E)
                : null;
        InvoiceCompletionSnapshot invoiceSnapshot = invoiceCompletionSnapshot(line, indexedInvoices);

        return new OrderLineResponse(
                line.getId(),
                line.getOrderGroupId(),
                line.getCustomerId(),
                customerName,
                line.getOrderDate(),
                line.getInvoiceDate(),
                invoiceSnapshot.status(),
                invoiceSnapshot.invoicedSalesAmount(),
                invoiceSnapshot.invoicedQuantity(),
                showSensitive ? commissionAmountText(invoiceSnapshot, commissionRates) : "",
                line.getSalesGroup(),
                line.getCustomerOrderDept(),
                line.getCustomerOrderContact(),
                line.getCustomerPurchaser(),
                customerContactAddress,
                customerContactPerson,
                line.getPoNo1(),
                line.getPoNo2(),
                line.getPoNo3(),
                line.getCustomerPartNo(),
                line.getProductId(),
                line.getSkuCode(),
                line.getCustomerDescription(),
                line.getProductName(),
                line.getModel(),
                line.getBrand(),
                line.getQuantity(),
                line.getUnit(),
                line.getSalesPrice(),
                line.getSalesAmount(),
                salesPriceInTax,
                salesAmountInTax,
                line.getAssignee(),
                line.getStatus(),
                line.getStatus().getLabel(),
                showSensitive ? line.getCostPrice() : null,
                showSensitive ? line.getCostAmount() : null,
                costPriceInTax,
                costAmountInTax,
                line.getAttachmentNote(),
                Math.toIntExact(attachmentCount),
                line.getSupplierId(),
                supplierName,
                line.getSupplierContact(),
                line.getSupplierContactInfo(),
                grossProfitRate,
                salesCommission1,
                salesCommission2,
                salesCommission3,
                salesCommission4,
                salesCommission5,
                showSensitive ? commissionRates.stream().map(SkuCommissionRateResponse::from).toList() : List.of(),
                showSensitive ? line.getGrossProfit() : null,
                grossProfitInTax,
                showSensitive ? line.getTaxAmount() : null,
                showSensitive ? line.getRentExpense() : null,
                showSensitive ? line.getSalaryExpense() : null,
                showSensitive ? line.getOtherExpense() : null,
                showSensitive ? line.getNetProfitExTax() : null,
                showSensitive ? line.getNetProfitInTax() : null,
                showSensitive ? line.getNetProfitRate() : null,
                line.getSkuId(),
                line.getRemarks(),
                line.getInvoiceAmount(),
                line.getTaxRate(),
                line.getSettlementStatus(),
                line.getSettlementStatus().getLabel(),
                showSensitive
        );
    }

    private InvoiceCompletionSnapshot invoiceCompletionSnapshot(OrderLine line) {
        return invoiceCompletionSnapshot(line, null);
    }

    private InvoiceCompletionSnapshot invoiceCompletionSnapshot(
            OrderLine line,
            Map<String, List<InvoiceInfo>> indexedInvoices
    ) {
        List<InvoiceInfo> invoices;
        if (indexedInvoices != null) {
            invoices = OrderLineInvoiceCompletion.invoicesForLine(line, indexedInvoices);
        } else {
            Map<String, List<InvoiceInfo>> resolvedInvoices = OrderLineInvoiceCompletion.indexInvoicesByOrderNo(
                    findInvoicesByOrderNos(OrderLineInvoiceCompletion.orderNoVariants(line))
            );
            invoices = OrderLineInvoiceCompletion.invoicesForLine(line, resolvedInvoices);
        }
        String status = OrderLineInvoiceCompletion.status(line, invoices);
        BigDecimal invoicedSalesAmount = invoices.isEmpty()
                ? null
                : invoices.stream()
                .map(InvoiceInfo::getSalesAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal invoicedQuantity = invoices.isEmpty()
                ? null
                : invoices.stream()
                .map(InvoiceInfo::getQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new InvoiceCompletionSnapshot(status, invoicedSalesAmount, invoicedQuantity);
    }

    private String commissionAmountText(
            InvoiceCompletionSnapshot invoiceSnapshot,
            List<SkuCommissionRate> commissionRates
    ) {
        if (invoiceSnapshot == null
                || "未开票".equals(invoiceSnapshot.status())
                || invoiceSnapshot.invoicedSalesAmount() == null
                || commissionRates == null
                || commissionRates.isEmpty()) {
            return "";
        }
        return commissionRates.stream()
                .filter(rate -> normalize(rate.getBeneficiary()).length() > 0 && rate.getRate() != null)
                .map(rate -> normalize(rate.getBeneficiary()) + "："
                        + invoiceSnapshot.invoicedSalesAmount()
                        .multiply(rate.getRate())
                        .setScale(2, RoundingMode.HALF_UP)
                        .toPlainString())
                .reduce((left, right) -> left + "\n" + right)
                .orElse("");
    }

    private record InvoiceCompletionSnapshot(
            String status,
            BigDecimal invoicedSalesAmount,
            BigDecimal invoicedQuantity
    ) {
    }

    private OrderGroupResponse toGroupResponse(OrderGroup group) {
        String customerName = customerRepository.findById(group.getCustomerId())
                .map(Customer::getCustomerName)
                .orElse("");
        return new OrderGroupResponse(
                group.getId(),
                group.getCustomerId(),
                customerName,
                group.getOrderDate(),
                group.getAssignee(),
                group.getSalesGroup(),
                group.getLineCount(),
                group.getTotalSalesAmount(),
                group.getSummaryStatus()
        );
    }

    private OrderLine requireAccessibleLine(Long id, UserAccount user) {
        OrderLine line = orderLineRepository.findById(id).orElseThrow(OrderNotFoundException::new);
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        if (!matchesScope(line, scope)) {
            throw new OrderAccessDeniedException("No permission to view this order line");
        }
        return line;
    }

    private boolean matchesScope(OrderLine line, CurrentUserService.DataScope scope) {
        if (scope.unrestricted()) {
            return true;
        }
        if (scope.salesGroup() != null) {
            return scope.salesGroup().equals(resolveSalesGroup(line));
        }
        return false;
    }

    private String resolveSalesGroup(OrderLine line) {
        String salesGroup = normalize(line.getSalesGroup());
        if (!salesGroup.isEmpty()) {
            return salesGroup;
        }
        if (line.getOrderGroupId() == null) {
            return "";
        }
        return orderGroupRepository.findById(line.getOrderGroupId())
                .map(group -> normalize(group.getSalesGroup()))
                .orElse("");
    }

    private boolean matchesScope(OrderGroup group, CurrentUserService.DataScope scope) {
        if (scope.unrestricted()) {
            return true;
        }
        if (scope.salesGroup() != null) {
            return scope.salesGroup().equals(group.getSalesGroup());
        }
        return false;
    }

    private void validateTransition(OrderLineStatus from, OrderLineStatus to, UserRole role) {
        Map<OrderLineStatus, Set<UserRole>> transitions = ALLOWED_TRANSITIONS.get(from);
        if (transitions == null || !transitions.containsKey(to)) {
            throw new InvalidStatusTransitionException("婵犵數濮烽弫鍛婃叏閻戣棄鏋侀柟闂寸绾惧鏌ｉ幇顒佹儓闁搞劌鍊块弻娑㈩敃閿濆棛顦ョ紓浣哄С閸楁娊寮诲☉妯锋斀闁告洦鍋勬慨銏ゆ⒑濞茶骞楅柟鐟版喘瀵鎮㈤搹鍦紲闂侀潧绻掓慨鐢告倶閸儲鈷戠紒瀣劵椤箓鏌涢弮鈧崹鍨嚕婵犳碍鍋勯悶娑掆偓鍏呭闂佹眹鍨洪鏍倿妤ｅ啫鍐€闁斥晛鍟扮弧鈧┑鐐茬墕閻忔繈鎮橀悩缁樼厪闁割偆鍠愰崐鎰偓娈垮枦椤曆囧煡婢跺á鐔兼煥鐎ｎ偅婢戦梻鍌欑閹测€趁洪敃鍌氱；闁告洦鍓氶崣蹇涙煛閸ャ儱鐏柍閿嬪灥闇夐柛蹇氬亹閹冲懐绱掓径妯烘灈闂囧绻濇繝鍌氭殶闁糕晪绲块埀顒侇問閸犳牠鈥﹂悜钘夋瀬闁圭増婢樺婵嬫煕鐏炲墽鐭婇柡瀣〒閳ь剝顫夊ú鏍礊婵犲洢鈧礁鈻庨幘宕囩暰閻熸粌绉剁槐鎾愁潩閼哥鎷婚梺绋挎湰閻熝呯玻閺冨牊鐓冪憸婊堝礈濞戙垹纾绘繛鎴欏灪閸ゆ劖銇勯弽顐粶闁稿被鍔戦弻鐔兼⒒鐎电濡介梺缁樻尵閸犳牠寮婚悢鍏兼優闁荤喖顣︾划璺侯渻閵堝倹娅撻柛鎾寸〒濡叉劙骞掑Δ濠冩櫓缂佺虎鍘鹃弻澶愬触椤愶附鈷戦弶鐐村椤︼箓鏌涙繝鍌涘仴妤犵偛锕幃娆撳传閸曞簺鍔戦弻鏇熷緞濡儤鐏嶉梺? " + from.getLabel() + " -> " + to.getLabel());
        }
        if (!transitions.get(to).contains(role)) {
            throw new OrderAccessDeniedException("No permission for this status transition");
        }
    }

    private void logFieldChange(Long entityId, String field, String oldValue, String newValue, UserAccount user) {
        operationLogService.logChange(user, ENTITY_ORDER_LINE, entityId, field, oldValue, newValue);
    }

    private String formatInvoiceSummary(LocalDate invoiceDate, BigDecimal invoiceAmount) {
        String dateText = invoiceDate == null ? "-" : invoiceDate.toString();
        String amountText = invoiceAmount == null ? "-" : invoiceAmount.toPlainString();
        return dateText + " / " + amountText;
    }

    private void persistErrors(Long batchId, List<ImportError> errors) {
        for (ImportError error : errors) {
            importErrorRepository.save(new ImportError(
                    batchId,
                    error.getRowNum(),
                    ImportErrorTexts.fieldFrom(error.getField()),
                    ImportErrorTexts.rawValueFrom(error.getRawValue()),
                    ImportErrorTexts.truncate(error.getMessage(), ImportErrorTexts.MAX_MESSAGE_LENGTH)
            ));
        }
    }

    private ImportBatchResponse toBatchResponse(ImportBatch batch, List<ImportError> errors) {
        List<ImportErrorResponse> errorResponses = importErrorRepository.findByBatchIdOrderByRowNumAsc(batch.getId()).stream()
                .map(ImportErrorResponse::from)
                .toList();
        if (errorResponses.isEmpty() && !errors.isEmpty()) {
            errorResponses = errors.stream()
                    .map(error -> new ImportErrorResponse(error.getRowNum(), error.getField(), error.getRawValue(), error.getMessage()))
                    .toList();
        }
        return ImportBatchResponse.from(batch, errorResponses);
    }

    private java.util.Optional<Customer> findActiveCustomer(String name) {
        return customerRepository.findByStatus(CustomerStatus.ACTIVE).stream()
                .filter(customer -> customer.matchesKeyword(name))
                .findFirst();
    }

    private OrderLineStatus parseStatus(String text) {
        if (text == null || text.isBlank()) {
            return OrderLineStatus.ORDERED;
        }
        String normalized = text.trim();
        OrderLineStatus legacy = mapLegacyStatus(normalized);
        if (legacy != null) {
            return legacy;
        }
        for (OrderLineStatus status : OrderLineStatus.values()) {
            if (status.name().equalsIgnoreCase(normalized) || status.getLabel().equals(normalized)) {
                return status;
            }
        }
        return OrderLineStatus.ORDERED;
    }

    private OrderLineStatus mapLegacyStatus(String text) {
        return switch (text) {
            case "PENDING_PURCHASE" -> OrderLineStatus.ORDERED;
            case "DELIVERED" -> OrderLineStatus.SHIPPED;
            case "PENDING_INVOICE", "INVOICED", "SETTLED" -> OrderLineStatus.SHIPPED;
            case "CUSTOMER_CANCELLED" -> OrderLineStatus.CUSTOMER_CANCELLED;
            default -> null;
        };
    }

    private LocalDate parseRequiredDate(String text, String field) {
        return ImportDateParser.parseRequired(text, field);
    }

    private BigDecimal parseDecimal(String text, String field) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        try {
            return new BigDecimal(text.trim().replace(",", ""));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(field + "闂傚倸鍊搁崐鎼佸磹閹间礁纾瑰瀣捣閻棗銆掑锝呬壕濡ょ姷鍋為悧鐘汇€侀弴銏犖ч柛銉㈡櫇閸樼娀姊绘担绋款棌闁稿鎳庣叅闁哄稁鍘肩壕濂告煏婵炑冨閺嬫垿妫呴銏″闁瑰嘲缍婇弫鎰緞婵犲嫮鏉搁梻浣虹帛椤ㄥ懘鎮ф繝鍌楁瀺闁靛繈鍊栭埛鎴犵磽娴ｇ櫢渚涢柣鎺楃畺閹绠涢弮鍌涘櫚闂佽鍨伴悧鎾崇暦閻旂⒈鏁嶆繛鎴炲笚鐎氳偐绱撻崒姘偓鐑芥倿閿曞倹鏅濋柍鍝勬噺閸婂潡鏌ｉ幇闈涘缂佺娀绠栭弻娑樷槈閸楃偞鐏嶇紓浣插亾闁逞屽墴濮? " + text);
        }
    }

    private BigDecimal parseOptionalDecimal(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return new BigDecimal(text.trim().replace(",", ""));
    }

    private boolean isBlankRow(Row row, Map<String, Integer> headerIndex) {
        return headerIndex.keySet().stream()
                .allMatch(header -> OrderExcelParser.getCellValue(row, headerIndex, header).isEmpty());
    }

    private boolean isDataRowBlank(Row row, Map<String, Integer> headerIndex, Map<String, String> fieldToHeader) {
        String customer = valueForField(row, headerIndex, fieldToHeader, "customer");
        String product = valueForField(row, headerIndex, fieldToHeader, "productId");
        String partNo = valueForField(row, headerIndex, fieldToHeader, "customerPartNo");
        return customer.isEmpty() && product.isEmpty() && partNo.isEmpty();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private void validateOrderLineLengths(
            ParsedOrderRow row,
            String productName,
            String model,
            String brand,
            String unit,
            String assignee,
            String salesGroup,
            String skuCode,
            String productId
    ) {
        validateLength("PO缂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁炬儳缍婇弻鐔兼⒒鐎靛壊妲紒鐐劤濠€閬嶅箟閹间焦鍋嬮柛顐ｇ箘閻熸煡姊虹粙娆惧剰妞ゆ垵顦靛濠氭晸閻樻彃鎯為梺鍓插亝濞诧箓寮抽幒鎾村弿?", row.poNo1(), LENGTH_64);
        validateLength("PO缂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁炬儳缍婇弻鐔兼⒒鐎靛壊妲紒鐐劤濠€閬嶅箟閹间焦鍋嬮柛顐ｇ箘閻熸煡姊虹粙娆惧剰妞ゆ垵顦靛濠氭晸閻樻彃鎯為梺鍓插亝濞诧箓寮抽幒鎾村弿?", row.poNo2(), LENGTH_64);
        validateLength("PO缂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁炬儳缍婇弻鐔兼⒒鐎靛壊妲紒鐐劤濠€閬嶅箟閹间焦鍋嬮柛顐ｇ箘閻熸煡姊虹粙娆惧剰妞ゆ垵顦靛濠氭晸閻樻彃鎯為梺鍓插亝濞诧箓寮抽幒鎾村弿?", row.poNo3(), LENGTH_64);
        validateLength("CustomerPartNo", row.customerPartNo(), LENGTH_64);
        validateLength("ProductId", productId, LENGTH_64);
        validateLength("SkuCode", skuCode, LENGTH_64);
        validateLength("ProductName", productName, LENGTH_128);
        validateLength("Model", model, LENGTH_256);
        validateLength("Brand", brand, LENGTH_64);
        validateLength("Unit", unit, LENGTH_32);
        validateLength("Assignee", assignee, LENGTH_64);
        validateLength("Status", row.statusText(), LENGTH_32);
        validateLength("Remarks", row.remarks(), LENGTH_512);
        validateLength("SalesGroup", salesGroup, LENGTH_64);
        validateLength("CustomerOrderDept", row.customerOrderDept(), LENGTH_128);
        validateLength("CustomerOrderContact", row.customerOrderContact(), LENGTH_64);
        validateLength("CustomerPurchaser", row.customerPurchaser(), LENGTH_64);
        validateLength("CustomerDescription", row.customerDescription(), LENGTH_512);
        validateLength("Attachment", row.attachmentNote(), LENGTH_256);
        validateLength("SupplierContact", row.supplierContact(), LENGTH_64);
        validateLength("SupplierContactInfo", row.supplierContactInfo(), LENGTH_128);
    }

    private void validateLength(String field, String value, int maxLength) {
        if (value != null && value.length() > maxLength) {
            throw new IllegalArgumentException(field + " length must be <= " + maxLength);
        }
    }

    private String valueOf(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private record ParsedOrderRow(
            String customerName,
            LocalDate orderDate,
            String invoiceDateText,
            String salesGroup,
            String customerOrderDept,
            String customerOrderContact,
            String customerPurchaser,
            String poNo1,
            String poNo2,
            String poNo3,
            String customerPartNo,
            String productId,
            String skuCode,
            String customerDescription,
            String productName,
            String model,
            String brand,
            BigDecimal quantity,
            String unit,
            BigDecimal salesPrice,
            BigDecimal salesAmount,
            BigDecimal salesPriceInTax,
            BigDecimal salesAmountInTax,
            String assignee,
            String statusText,
            BigDecimal costPrice,
            BigDecimal costAmount,
            BigDecimal costPriceInTax,
            BigDecimal costAmountInTax,
            String attachmentNote,
            String supplierName,
            String supplierContact,
            String supplierContactInfo,
            BigDecimal grossProfit,
            BigDecimal grossProfitInTax,
            BigDecimal taxAmount,
            BigDecimal rentExpense,
            BigDecimal salaryExpense,
            BigDecimal otherExpense,
            BigDecimal netProfitExTax,
            BigDecimal netProfitInTax,
            BigDecimal netProfitRate,
            String remarks
    ) {
    }

    public record AttachmentDownload(OrderAttachment attachment, Path path) {
    }
}
