package com.jieyue.ordercommission.dashboard;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.commission.CommissionService;
import com.jieyue.ordercommission.common.MonthRange;
import com.jieyue.ordercommission.customer.Customer;
import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfo;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoRepository;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoStatusSupport;
import com.jieyue.ordercommission.order.OrderGroup;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineInvoiceCompletion;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.order.OrderLineStatus;
import com.jieyue.ordercommission.order.OrderLineStatusSupport;
import com.jieyue.ordercommission.order.OrderService;
import com.jieyue.ordercommission.salesgroupinfo.SalesGroupInfo;
import com.jieyue.ordercommission.salesgroupinfo.SalesGroupInfoRepository;
import com.jieyue.ordercommission.salesgroupperson.SalesGroupPersonExpenseAggregate;
import com.jieyue.ordercommission.salesgroupperson.SalesGroupPersonRepository;
import com.jieyue.ordercommission.user.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final OrderService orderService;
    private final OrderLineRepository orderLineRepository;
    private final OrderGroupRepository orderGroupRepository;
    private final CommissionService commissionService;
    private final CustomerRepository customerRepository;
    private final CurrentUserService currentUserService;
    private final SalesGroupInfoRepository salesGroupInfoRepository;
    private final SalesGroupDashboardExpenseRepository expenseRepository;
    private final InvoiceInfoRepository invoiceInfoRepository;
    private final SalesGroupPersonRepository salesGroupPersonRepository;

    public DashboardService(
            OrderService orderService,
            OrderLineRepository orderLineRepository,
            OrderGroupRepository orderGroupRepository,
            CommissionService commissionService,
            CustomerRepository customerRepository,
            CurrentUserService currentUserService,
            SalesGroupInfoRepository salesGroupInfoRepository,
            SalesGroupDashboardExpenseRepository expenseRepository,
            InvoiceInfoRepository invoiceInfoRepository,
            SalesGroupPersonRepository salesGroupPersonRepository
    ) {
        this.orderService = orderService;
        this.orderLineRepository = orderLineRepository;
        this.orderGroupRepository = orderGroupRepository;
        this.commissionService = commissionService;
        this.customerRepository = customerRepository;
        this.currentUserService = currentUserService;
        this.salesGroupInfoRepository = salesGroupInfoRepository;
        this.expenseRepository = expenseRepository;
        this.invoiceInfoRepository = invoiceInfoRepository;
        this.salesGroupPersonRepository = salesGroupPersonRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary getSummary(String month, String monthFrom, String monthTo) {
        UserAccount user = currentUserService.requireCurrentUser();
        MonthRange range = MonthRange.resolve(month, monthFrom, monthTo);
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        int orderedCount = (int) orderService.countByStatus(OrderLineStatus.ORDERED, user);
        int arrivedCount = (int) orderService.countByStatus(OrderLineStatus.ARRIVED, user);
        int shippedCount = (int) orderService.countByStatus(OrderLineStatus.SHIPPED, user);
        BigDecimal monthlyCommission = scope.unrestricted()
                ? commissionService.commissionTotalForRange(range)
                : BigDecimal.ZERO;

        List<RecentOrderLine> recent = orderService.findRecentLines(5, user).stream()
                .map(this::toRecent)
                .toList();

        return new DashboardSummary(
                range.label(),
                range.from().toString(),
                range.to().toString(),
                new DashboardMetrics(orderedCount, arrivedCount, shippedCount, monthlyCommission),
                recent,
                buildSalesGroupStatistics(user, range)
        );
    }

    public String resolveMonthRangeLabel(String month, String monthFrom, String monthTo) {
        return MonthRange.resolve(month, monthFrom, monthTo).label();
    }

    @Transactional
    public SalesGroupDashboardRow updateSalesGroupExpenses(
            String salesGroup,
            String month,
            String monthFrom,
            String monthTo,
            SalesGroupDashboardExpenseRequest request
    ) {
        UserAccount user = currentUserService.requireCurrentUser();
        MonthRange range = MonthRange.resolve(month, monthFrom, monthTo);
        if (!range.isSingleMonth()) {
            throw new IllegalArgumentException("跨月查询时不支持录入费用，请选择相同的起止月份");
        }
        String group = normalize(salesGroup);
        if (group.isEmpty()) {
            throw new IllegalArgumentException("销售组不能为空");
        }
        String monthKey = range.to().toString();
        SalesGroupDashboardExpense expense = expenseRepository.findBySalesGroupAndMonth(group, monthKey)
                .orElseGet(() -> new SalesGroupDashboardExpense(group, monthKey));
        expense.updateManualExpenses(request);
        expenseRepository.save(expense);
        Map<String, PersonExpenseTotals> personExpensesByGroup = loadPersonExpensesByGroup();
        return buildSalesGroupStatistics(user, range).stream()
                .filter(row -> row.salesGroup().equals(group))
                .findFirst()
                .orElseGet(() -> buildRow(
                        group,
                        RevenueTotals.ZERO,
                        null,
                        List.of(expense),
                        personExpensesByGroup.getOrDefault(group, PersonExpenseTotals.ZERO),
                        range
                ));
    }

    @Transactional(readOnly = true)
    public byte[] exportSalesGroupStatistics(String month, String monthFrom, String monthTo) throws IOException {
        UserAccount user = currentUserService.requireCurrentUser();
        List<SalesGroupDashboardRow> rows = buildSalesGroupStatistics(user, MonthRange.resolve(month, monthFrom, monthTo));
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("销售组维度统计");
            Row header = sheet.createRow(0);
            List<String> headers = List.of(
                    "销售组",
                    "年营业额",
                    "当月营业额",
                    "年订单金额",
                    "当月订单金额",
                    "累计订单(件)",
                    "当月订单件(件)",
                    "待处理订单(件)",
                    "已开票对象的采购成本",
                    "差额",
                    "工资薪金",
                    "招待",
                    "商务",
                    "房租",
                    "其他(财务/等)",
                    "税金",
                    "净利润"
            );
            for (int i = 0; i < headers.size(); i++) {
                header.createCell(i).setCellValue(headers.get(i));
                sheet.setColumnWidth(i, 16 * 256);
            }
            int rowIndex = 1;
            for (SalesGroupDashboardRow item : rows) {
                Row row = sheet.createRow(rowIndex++);
                int col = 0;
                row.createCell(col++).setCellValue(item.salesGroup());
                setDecimal(row, col++, item.annualRevenue());
                setDecimal(row, col++, item.monthlyRevenue());
                setDecimal(row, col++, item.annualOrderAmount());
                setDecimal(row, col++, item.monthlyOrderAmount());
                setDecimal(row, col++, item.totalOrderQuantity());
                setDecimal(row, col++, item.monthlyOrderQuantity());
                row.createCell(col++).setCellValue(item.pendingOrderCount());
                setDecimal(row, col++, item.monthlyInvoicedPurchaseCost());
                setDecimal(row, col++, item.difference());
                setDecimal(row, col++, item.salaryExpense());
                setDecimal(row, col++, item.entertainmentExpense());
                setDecimal(row, col++, item.businessExpense());
                setDecimal(row, col++, item.rentExpense());
                setDecimal(row, col++, item.otherExpense());
                setDecimal(row, col++, item.taxExpense());
                setDecimal(row, col, item.netProfit());
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private List<SalesGroupDashboardRow> buildSalesGroupStatistics(UserAccount user, MonthRange range) {
        List<OrderLine> visibleLines = orderService.findVisibleOrderLines(user).stream()
                .filter(OrderLineStatusSupport::isActive)
                .toList();
        Map<Long, String> salesGroupByGroupId = loadSalesGroupByGroupId(visibleLines);
        Map<String, RevenueTotals> invoiceRevenueByGroup = buildInvoiceRevenueByGroup(visibleLines, salesGroupByGroupId, range);
        Map<String, SalesGroupOrderStatisticsAggregate> orderStatisticsByGroup = loadOrderStatisticsBySalesGroup(user, range);
        Map<String, List<SalesGroupDashboardExpense>> expensesByGroup = loadExpensesByGroup(range);
        Map<String, PersonExpenseTotals> personExpensesByGroup = loadPersonExpensesByGroup();

        TreeSet<String> groups = new TreeSet<>();
        groups.addAll(salesGroupInfoRepository.findAll().stream()
                .map(SalesGroupInfo::getCompanyShortName)
                .map(this::normalize)
                .filter(value -> !value.isEmpty())
                .toList());
        groups.addAll(orderStatisticsByGroup.keySet().stream().filter(value -> !value.isEmpty()).toList());
        groups.addAll(invoiceRevenueByGroup.keySet());
        groups.addAll(expensesByGroup.keySet());
        groups.addAll(personExpensesByGroup.keySet());

        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        if (scope.salesGroup() != null) {
            groups.removeIf(group -> !scope.salesGroup().equals(group));
        }

        List<SalesGroupDashboardRow> rows = new ArrayList<>();
        for (String group : groups) {
            rows.add(buildRow(
                    group,
                    invoiceRevenueByGroup.getOrDefault(group, RevenueTotals.ZERO),
                    orderStatisticsByGroup.get(group),
                    expensesByGroup.get(group),
                    personExpensesByGroup.getOrDefault(group, PersonExpenseTotals.ZERO),
                    range
            ));
        }
        rows.sort(Comparator.comparing(SalesGroupDashboardRow::salesGroup));
        return rows;
    }

    private Map<String, List<SalesGroupDashboardExpense>> loadExpensesByGroup(MonthRange range) {
        return expenseRepository.findByMonthGreaterThanEqualAndMonthLessThanEqual(
                        range.from().toString(),
                        range.to().toString()
                ).stream()
                .collect(Collectors.groupingBy(SalesGroupDashboardExpense::getSalesGroup));
    }

    private Map<String, SalesGroupOrderStatisticsAggregate> loadOrderStatisticsBySalesGroup(UserAccount user, MonthRange range) {
        CurrentUserService.DataScope scope = currentUserService.resolveDataScope(user);
        LocalDate yearStart = LocalDate.of(range.to().getYear(), 1, 1);
        LocalDate nextYearStart = yearStart.plusYears(1);
        return orderLineRepository.aggregateSalesGroupOrderStatistics(
                yearStart,
                nextYearStart,
                range.periodStart(),
                range.periodEndExclusive(),
                scope.unrestricted() ? null : scope.assignee(),
                scope.unrestricted() ? null : scope.salesGroup()
        ).stream().collect(Collectors.toMap(
                aggregate -> normalize(aggregate.getSalesGroup()),
                Function.identity(),
                (left, right) -> left
        ));
    }

    private Map<String, RevenueTotals> buildInvoiceRevenueByGroup(
            List<OrderLine> visibleLines,
            Map<Long, String> salesGroupByGroupId,
            MonthRange range
    ) {
        LocalDate yearStart = LocalDate.of(range.to().getYear(), 1, 1);
        LocalDate nextYearStart = yearStart.plusYears(1);
        LocalDate periodStart = range.periodStart();
        LocalDate periodEndExclusive = range.periodEndExclusive();
        Map<String, String> salesGroupByOrderNo = buildSalesGroupByOrderNoVariants(visibleLines, salesGroupByGroupId);

        return invoiceInfoRepository.findAll().stream()
                .filter(InvoiceInfoStatusSupport::isActive)
                .filter(invoice -> !normalize(invoice.getOrderNo()).isEmpty())
                .filter(invoice -> salesGroupByOrderNo.containsKey(normalize(invoice.getOrderNo())))
                .collect(Collectors.groupingBy(
                        invoice -> salesGroupByOrderNo.get(normalize(invoice.getOrderNo())),
                        Collectors.collectingAndThen(Collectors.toList(), invoices -> {
                            BigDecimal annualRevenue = sum(invoices.stream()
                                    .filter(invoice -> inRange(invoiceInfoDate(invoice), yearStart, nextYearStart))
                                    .map(InvoiceInfo::getSalesAmount)
                                    .toList());
                            BigDecimal monthlyRevenue = sum(invoices.stream()
                                    .filter(invoice -> inRange(invoiceInfoDate(invoice), periodStart, periodEndExclusive))
                                    .map(InvoiceInfo::getSalesAmount)
                                    .toList());
                            return new RevenueTotals(annualRevenue, monthlyRevenue);
                        })
                ));
    }

    private Map<String, String> buildSalesGroupByOrderNoVariants(
            List<OrderLine> visibleLines,
            Map<Long, String> salesGroupByGroupId
    ) {
        Map<String, String> salesGroupByOrderNo = new java.util.HashMap<>();
        for (OrderLine line : visibleLines) {
            String salesGroup = resolveSalesGroup(line, salesGroupByGroupId);
            for (String orderNo : OrderLineInvoiceCompletion.orderNoVariants(line)) {
                salesGroupByOrderNo.putIfAbsent(orderNo, salesGroup);
            }
        }
        return salesGroupByOrderNo;
    }

    private LocalDate invoiceInfoDate(InvoiceInfo invoiceInfo) {
        return invoiceInfo.getInvoiceDate();
    }

    private SalesGroupDashboardRow buildRow(
            String salesGroup,
            RevenueTotals revenueTotals,
            SalesGroupOrderStatisticsAggregate orderStatistics,
            List<SalesGroupDashboardExpense> expenses,
            PersonExpenseTotals personExpenses,
            MonthRange range
    ) {
        BigDecimal annualOrderAmount = amount(orderStatistics == null ? null : orderStatistics.getAnnualOrderAmount());
        BigDecimal monthlyOrderAmount = amount(orderStatistics == null ? null : orderStatistics.getMonthlyOrderAmount());
        BigDecimal totalOrderQuantity = amount(orderStatistics == null ? null : orderStatistics.getTotalOrderQuantity());
        BigDecimal monthlyOrderQuantity = amount(orderStatistics == null ? null : orderStatistics.getMonthlyOrderQuantity());
        long pendingOrderCount = orderStatistics == null ? 0L : orderStatistics.getPendingOrderCount();
        BigDecimal monthlyInvoicedPurchaseCost = amount(orderStatistics == null ? null : orderStatistics.getMonthlyInvoicedPurchaseCost());
        BigDecimal difference = monthlyOrderAmount.subtract(monthlyInvoicedPurchaseCost);

        BigDecimal salary = resolveExpenseAmount(expenses, SalesGroupDashboardExpense::getSalaryExpense, personExpenses.salaryExpense());
        BigDecimal entertainment = resolveExpenseAmount(expenses, SalesGroupDashboardExpense::getEntertainmentExpense, BigDecimal.ZERO);
        BigDecimal business = resolveExpenseAmount(expenses, SalesGroupDashboardExpense::getBusinessExpense, BigDecimal.ZERO);
        BigDecimal rent = resolveExpenseAmount(expenses, SalesGroupDashboardExpense::getRentExpense, personExpenses.rentExpense());
        BigDecimal other = resolveExpenseAmount(expenses, SalesGroupDashboardExpense::getOtherExpense, personExpenses.otherExpense());
        BigDecimal tax = resolveExpenseAmount(expenses, SalesGroupDashboardExpense::getTaxExpense, personExpenses.taxExpense());
        BigDecimal netProfit = BigDecimal.ZERO.compareTo(difference) == 0
                ? BigDecimal.ZERO
                : difference
                        .subtract(salary)
                        .subtract(entertainment)
                        .subtract(business)
                        .subtract(rent)
                        .subtract(other)
                        .subtract(tax);

        return new SalesGroupDashboardRow(
                salesGroup,
                revenueTotals.annualRevenue(),
                revenueTotals.monthlyRevenue(),
                annualOrderAmount,
                monthlyOrderAmount,
                totalOrderQuantity,
                monthlyOrderQuantity,
                pendingOrderCount,
                monthlyInvoicedPurchaseCost,
                difference,
                salary,
                entertainment,
                business,
                rent,
                other,
                tax,
                netProfit
        );
    }

    private RecentOrderLine toRecent(OrderLine line) {
        String customerName = customerRepository.findById(line.getCustomerId())
                .map(Customer::getCustomerName)
                .orElse("");
        String poNo = line.getPoNo1() != null ? line.getPoNo1() : "";
        String productId = line.getProductId() != null ? line.getProductId() : "";
        return new RecentOrderLine(
                customerName,
                poNo,
                productId,
                line.getAssignee() != null ? line.getAssignee() : "",
                line.getStatus().getLabel()
        );
    }

    private Map<Long, String> loadSalesGroupByGroupId(List<OrderLine> lines) {
        Set<Long> groupIds = lines.stream()
                .map(OrderLine::getOrderGroupId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (groupIds.isEmpty()) {
            return Map.of();
        }
        return orderGroupRepository.findAllById(groupIds).stream()
                .collect(Collectors.toMap(
                        OrderGroup::getId,
                        group -> normalize(group.getSalesGroup()),
                        (left, right) -> left
                ));
    }

    private String resolveSalesGroup(OrderLine line, Map<Long, String> salesGroupByGroupId) {
        String salesGroup = normalize(line.getSalesGroup());
        if (!salesGroup.isEmpty()) {
            return salesGroup;
        }
        return salesGroupByGroupId.getOrDefault(line.getOrderGroupId(), "");
    }

    private Map<String, PersonExpenseTotals> loadPersonExpensesByGroup() {
        return salesGroupPersonRepository.aggregateExpensesBySalesGroup().stream()
                .collect(Collectors.toMap(
                        aggregate -> normalize(aggregate.getSalesGroup()),
                        aggregate -> new PersonExpenseTotals(
                                scaleAmount(aggregate.getSalaryTotal()),
                                scaleAmount(aggregate.getRentTotal()),
                                scaleAmount(aggregate.getOtherExpenseTotal()),
                                scaleAmount(aggregate.getTaxAmountTotal())
                        ),
                        (left, right) -> left
                ));
    }

    private BigDecimal scaleAmount(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveExpenseAmount(
            List<SalesGroupDashboardExpense> expenses,
            Function<SalesGroupDashboardExpense, BigDecimal> getter,
            BigDecimal fallback
    ) {
        if (expenses == null || expenses.isEmpty()) {
            return amount(fallback);
        }
        boolean hasManualValue = expenses.stream().anyMatch(expense -> getter.apply(expense) != null);
        if (!hasManualValue) {
            return amount(fallback);
        }
        return expenses.stream()
                .map(getter)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean inRange(LocalDate date, LocalDate startInclusive, LocalDate endExclusive) {
        return date != null && !date.isBefore(startInclusive) && date.isBefore(endExclusive);
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return values.stream()
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private void setDecimal(Row row, int col, BigDecimal value) {
        if (value != null) {
            row.createCell(col).setCellValue(value.doubleValue());
        } else {
            row.createCell(col).setCellValue("");
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private record RevenueTotals(BigDecimal annualRevenue, BigDecimal monthlyRevenue) {
        private static final RevenueTotals ZERO = new RevenueTotals(BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private record PersonExpenseTotals(
            BigDecimal salaryExpense,
            BigDecimal rentExpense,
            BigDecimal otherExpense,
            BigDecimal taxExpense
    ) {
        private static final PersonExpenseTotals ZERO = new PersonExpenseTotals(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
    }
}
