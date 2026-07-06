package com.jieyue.ordercommission;

import com.jayway.jsonpath.JsonPath;
import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.order.OrderGroup;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.order.OrderLineStatus;
import com.jieyue.ordercommission.order.SettlementStatus;
import com.jieyue.ordercommission.pricing.PricingService;
import com.jieyue.ordercommission.salesgroupperson.SalesGroupPerson;
import com.jieyue.ordercommission.salesgroupperson.SalesGroupPersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderLineRepository orderLineRepository;

    @Autowired
    private OrderGroupRepository orderGroupRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private PricingService pricingService;

    @Autowired
    private SalesGroupPersonRepository salesGroupPersonRepository;

    @Test
    void healthEndpointReportsServiceIsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("order-commission-system"));
    }

    @Test
    void dashboardSummaryRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("未登录或登录已失效"));
    }

    @Test
    void dashboardSummaryReturnsMetricsAndRecentOrderLines() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedMonth").isString())
                .andExpect(jsonPath("$.metrics.orderedCount").isNumber())
                .andExpect(jsonPath("$.metrics.arrivedCount").isNumber())
                .andExpect(jsonPath("$.metrics.shippedCount").isNumber())
                .andExpect(jsonPath("$.metrics.monthlyCommission").isNumber())
                .andExpect(jsonPath("$.recentOrderLines", hasSize(greaterThanOrEqualTo(0))))
                .andExpect(jsonPath("$.salesGroupStatistics", hasSize(greaterThanOrEqualTo(0))));
    }

    @Test
    void dashboardSummaryAcceptsMonthParameter() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        YearMonth selectedMonth = YearMonth.now().minusMonths(1);

        mockMvc.perform(get("/api/dashboard/summary")
                        .param("month", selectedMonth.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedMonth").value(selectedMonth.toString()))
                .andExpect(jsonPath("$.selectedMonthFrom").value(selectedMonth.toString()))
                .andExpect(jsonPath("$.selectedMonthTo").value(selectedMonth.toString()));
    }

    @Test
    void dashboardSummaryAcceptsMonthRangeParameter() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(get("/api/dashboard/summary")
                        .param("monthFrom", "2026-01")
                        .param("monthTo", "2026-03")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedMonth").value("2026-01~2026-03"))
                .andExpect(jsonPath("$.selectedMonthFrom").value("2026-01"))
                .andExpect(jsonPath("$.selectedMonthTo").value("2026-03"));
    }

    @Test
    void salesGroupStatisticsAggregateOrderAmountsForJy() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MvcResult result = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> rows = JsonPath.read(result.getResponse().getContentAsString(), "$.salesGroupStatistics");
        Map<String, Object> jyRow = rows.stream()
                .filter(row -> "JY".equals(row.get("salesGroup")))
                .findFirst()
                .orElseThrow();

        assertThat(jyRow.get("annualOrderAmount")).isNotNull();
        assertThat(((Number) jyRow.get("annualOrderAmount")).doubleValue()).isGreaterThan(0);
        assertThat(jyRow.get("monthlyOrderAmount")).isNotNull();
        assertThat(((Number) jyRow.get("monthlyOrderAmount")).doubleValue()).isGreaterThan(0);
        assertThat(((Number) jyRow.get("annualOrderAmount")).doubleValue())
                .isGreaterThanOrEqualTo(((Number) jyRow.get("monthlyOrderAmount")).doubleValue());
    }

    @Test
    void salesGroupStatisticsExcludeCustomerCancelledOrders() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long customerId = customerRepository.findAll().get(0).getId();

        MvcResult baselineResult = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        Map<String, Object> jyBaseline = readSalesGroupRow(baselineResult, "JY");
        double baselineAnnual = ((Number) jyBaseline.get("annualOrderAmount")).doubleValue();
        double baselineQuantity = ((Number) jyBaseline.get("totalOrderQuantity")).doubleValue();

        seedOrderLineWithInvoice(customerId, "PO-DASH-CANCEL", "", "JY", "JY", new BigDecimal("800.0000"));

        MvcResult beforeCancel = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        Map<String, Object> beforeRow = readSalesGroupRow(beforeCancel, "JY");
        assertThat(((Number) beforeRow.get("annualOrderAmount")).doubleValue()).isEqualTo(baselineAnnual + 800.0);
        assertThat(((Number) beforeRow.get("totalOrderQuantity")).doubleValue()).isEqualTo(baselineQuantity + 1.0);

        OrderLine cancelledLine = orderLineRepository.findAll().stream()
                .filter(line -> "PO-DASH-CANCEL".equals(line.getPoNo1()))
                .findFirst()
                .orElseThrow();
        cancelledLine.updateStatus(OrderLineStatus.CUSTOMER_CANCELLED);
        orderLineRepository.save(cancelledLine);

        MvcResult afterCancel = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        Map<String, Object> afterRow = readSalesGroupRow(afterCancel, "JY");
        assertThat(((Number) afterRow.get("annualOrderAmount")).doubleValue()).isEqualTo(baselineAnnual);
        assertThat(((Number) afterRow.get("totalOrderQuantity")).doubleValue()).isEqualTo(baselineQuantity);
    }

    private Map<String, Object> readSalesGroupRow(MvcResult result, String salesGroup) throws Exception {
        List<Map<String, Object>> rows = JsonPath.read(result.getResponse().getContentAsString(), "$.salesGroupStatistics");
        return rows.stream()
                .filter(row -> salesGroup.equals(row.get("salesGroup")))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void salesGroupStatisticsAggregateInvoiceRevenueForDashedOrderNo() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long customerId = customerRepository.findAll().get(0).getId();
        seedOrderLineWithInvoice(customerId, "PO-DASH-1", "02", "", "JY", new BigDecimal("500.0000"));

        mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "%sT10:00:00",
                                  "orderNo": "PO-DASH-1-02",
                                  "productId": "SKU-INV",
                                  "productName": "开票测试",
                                  "quantity": 1,
                                  "salesAmount": 500,
                                  "invoiceDate": "%s"
                                }
                                """.formatted(YearMonth.now().atDay(1), YearMonth.now().atDay(1))))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> rows = JsonPath.read(result.getResponse().getContentAsString(), "$.salesGroupStatistics");
        Map<String, Object> jyRow = rows.stream()
                .filter(row -> "JY".equals(row.get("salesGroup")))
                .findFirst()
                .orElseThrow();

        assertThat(((Number) jyRow.get("monthlyRevenue")).doubleValue()).isGreaterThan(0);
        assertThat(((Number) jyRow.get("annualRevenue")).doubleValue())
                .isGreaterThanOrEqualTo(((Number) jyRow.get("monthlyRevenue")).doubleValue());
    }

    @Test
    void salesGroupStatisticsUseOrderGroupWhenLineSalesGroupMissing() throws Exception {
        long customerId = customerRepository.findAll().get(0).getId();
        OrderGroup group = orderGroupRepository.save(new OrderGroup(
                customerId,
                LocalDate.now(),
                "王伟昭",
                "JY",
                0,
                BigDecimal.ZERO,
                "无"
        ));
        PricingService.AmountResult amounts = pricingService.calculate(
                BigDecimal.ONE,
                new BigDecimal("100.0000"),
                new BigDecimal("50.0000")
        );
        orderLineRepository.save(new OrderLine(
                group.getId(),
                customerId,
                LocalDate.now(),
                "PO-GROUP-1",
                "01",
                null,
                null,
                "SKU-1",
                "测试商品",
                null,
                null,
                BigDecimal.ONE,
                "件",
                new BigDecimal("100.0000"),
                new BigDecimal("50.0000"),
                amounts.salesAmount(),
                amounts.costAmount(),
                amounts.grossProfit(),
                "王伟昭",
                OrderLineStatus.ORDERED,
                null,
                null,
                null,
                PricingService.DEFAULT_TAX_RATE,
                SettlementStatus.UNSETTLED,
                null
        ));

        String token = loginAndGetToken("sales", "sales123");
        MvcResult result = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> rows = JsonPath.read(result.getResponse().getContentAsString(), "$.salesGroupStatistics");
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("salesGroup")).isEqualTo("JY");
        assertThat(((Number) rows.get(0).get("monthlyOrderAmount")).doubleValue()).isGreaterThan(0);
    }

    @Test
    void salesGroupStatisticsUseResolvedSalesGroupForOrderAmounts() throws Exception {
        long customerId = customerRepository.findAll().get(0).getId();
        OrderGroup group = orderGroupRepository.save(new OrderGroup(
                customerId,
                YearMonth.now().atDay(10),
                "王伟昭",
                "ZZ",
                0,
                BigDecimal.ZERO,
                "无"
        ));
        PricingService.AmountResult amounts = pricingService.calculate(
                new BigDecimal("2"),
                new BigDecimal("150.0000"),
                new BigDecimal("80.0000")
        );
        orderLineRepository.save(new OrderLine(
                group.getId(),
                customerId,
                YearMonth.now().atDay(10),
                "PO-LM-AGG-1",
                "01",
                null,
                null,
                "SKU-LM",
                "LM统计测试",
                null,
                null,
                new BigDecimal("2"),
                "件",
                new BigDecimal("150.0000"),
                new BigDecimal("80.0000"),
                amounts.salesAmount(),
                amounts.costAmount(),
                amounts.grossProfit(),
                "王伟昭",
                OrderLineStatus.ORDERED,
                null,
                null,
                null,
                PricingService.DEFAULT_TAX_RATE,
                SettlementStatus.UNSETTLED,
                null
        ));

        String token = loginAndGetToken("admin", "admin123");
        MvcResult result = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> rows = JsonPath.read(result.getResponse().getContentAsString(), "$.salesGroupStatistics");
        Map<String, Object> zzRow = rows.stream()
                .filter(row -> "ZZ".equals(row.get("salesGroup")))
                .findFirst()
                .orElseThrow();

        assertThat(((Number) zzRow.get("monthlyOrderAmount")).doubleValue()).isEqualTo(300.0);
        assertThat(((Number) zzRow.get("annualOrderAmount")).doubleValue()).isEqualTo(300.0);
    }

    @Test
    void monthlyCommissionIsHiddenForScopedUsers() throws Exception {
        String adminToken = loginAndGetToken("admin", "admin123");
        String salesToken = loginAndGetToken("sales", "sales123");

        MvcResult adminResult = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        Number adminCommission = JsonPath.read(adminResult.getResponse().getContentAsString(), "$.metrics.monthlyCommission");

        MvcResult salesResult = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + salesToken))
                .andExpect(status().isOk())
                .andReturn();
        Number salesCommission = JsonPath.read(salesResult.getResponse().getContentAsString(), "$.metrics.monthlyCommission");

        assertThat(salesCommission.doubleValue()).isZero();
        assertThat(adminCommission.doubleValue()).isGreaterThanOrEqualTo(0);
    }

    private void seedOrderLineWithInvoice(
            long customerId,
            String poNo1,
            String poNo2,
            String lineSalesGroup,
            String groupSalesGroup,
            BigDecimal salesAmount
    ) {
        OrderGroup group = orderGroupRepository.save(new OrderGroup(
                customerId,
                LocalDate.now(),
                "王伟昭",
                groupSalesGroup,
                0,
                BigDecimal.ZERO,
                "无"
        ));
        PricingService.AmountResult amounts = pricingService.calculate(
                BigDecimal.ONE,
                salesAmount,
                salesAmount.multiply(new BigDecimal("0.5"))
        );
        orderLineRepository.save(new OrderLine(
                group.getId(),
                customerId,
                LocalDate.now(),
                poNo1,
                poNo2,
                null,
                null,
                "SKU-INV",
                "开票测试",
                null,
                null,
                BigDecimal.ONE,
                "件",
                salesAmount,
                salesAmount.multiply(new BigDecimal("0.5")),
                amounts.salesAmount(),
                amounts.costAmount(),
                amounts.grossProfit(),
                "王伟昭",
                OrderLineStatus.SHIPPED,
                null,
                null,
                null,
                PricingService.DEFAULT_TAX_RATE,
                SettlementStatus.UNSETTLED,
                lineSalesGroup
        ));
    }

    @Test
    void updateSalesGroupExpensesReturnsCalculatedRow() throws Exception {
        seedSalesGroupPersonExpenses();
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(put("/api/dashboard/sales-groups/JY/expenses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "salaryExpense": 9999,
                                  "entertainmentExpense": 200,
                                  "businessExpense": 300,
                                  "rentExpense": 9999,
                                  "otherExpense": 9999,
                                  "taxExpense": 9999
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salesGroup").value("JY"))
                .andExpect(jsonPath("$.salaryExpense").value(8000))
                .andExpect(jsonPath("$.entertainmentExpense").value(200))
                .andExpect(jsonPath("$.businessExpense").value(300))
                .andExpect(jsonPath("$.rentExpense").value(1500))
                .andExpect(jsonPath("$.otherExpense").value(360))
                .andExpect(jsonPath("$.taxExpense").value(300))
                .andExpect(jsonPath("$.netProfit").isNumber());
    }

    @Test
    void salesGroupStatisticsAggregatePersonExpensesForJy() throws Exception {
        seedSalesGroupPersonExpenses();
        String token = loginAndGetToken("admin", "admin123");

        MvcResult result = mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> rows = JsonPath.read(result.getResponse().getContentAsString(), "$.salesGroupStatistics");
        Map<String, Object> jyRow = rows.stream()
                .filter(row -> "JY".equals(row.get("salesGroup")))
                .findFirst()
                .orElseThrow();

        assertThat(((Number) jyRow.get("salaryExpense")).doubleValue()).isEqualTo(8000);
        assertThat(((Number) jyRow.get("rentExpense")).doubleValue()).isEqualTo(1500);
        assertThat(((Number) jyRow.get("otherExpense")).doubleValue()).isEqualTo(360);
        assertThat(((Number) jyRow.get("taxExpense")).doubleValue()).isEqualTo(300);
    }

    private void seedSalesGroupPersonExpenses() {
        salesGroupPersonRepository.deleteAll();
        salesGroupPersonRepository.save(new SalesGroupPerson(
                "JY",
                "王伟昭",
                "",
                new BigDecimal("5000.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("200.00"),
                new BigDecimal("150.00")
        ));
        salesGroupPersonRepository.save(new SalesGroupPerson(
                "JY",
                "方君玉",
                "",
                new BigDecimal("3000.00"),
                new BigDecimal("500.00"),
                new BigDecimal("100.00"),
                new BigDecimal("210.00")
        ));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }
}
