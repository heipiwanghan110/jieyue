package com.jieyue.ordercommission.order;

import com.jayway.jsonpath.JsonPath;
import com.jieyue.ordercommission.commission.CommissionDetailRepository;
import com.jieyue.ordercommission.commission.CommissionRuleRepository;
import com.jieyue.ordercommission.commission.CommissionSettlementRepository;
import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.importbatch.ImportBatchRepository;
import com.jieyue.ordercommission.importbatch.ImportErrorRepository;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoRepository;
import com.jieyue.ordercommission.sku.SkuRepository;
import com.jieyue.ordercommission.supplier.SupplierRepository;
import com.jieyue.ordercommission.support.ExcelTestHelper;
import com.jieyue.ordercommission.user.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private SkuRepository skuRepository;
    @Autowired
    private OrderLineRepository orderLineRepository;
    @Autowired
    private OrderGroupRepository orderGroupRepository;
    @Autowired
    private OperationLogRepository operationLogRepository;
    @Autowired
    private OrderAttachmentRepository orderAttachmentRepository;
    @Autowired
    private ImportBatchRepository importBatchRepository;
    @Autowired
    private ImportErrorRepository importErrorRepository;
    @Autowired
    private CommissionRuleRepository commissionRuleRepository;
    @Autowired
    private CommissionSettlementRepository commissionSettlementRepository;
    @Autowired
    private CommissionDetailRepository commissionDetailRepository;
    @Autowired
    private InvoiceInfoRepository invoiceInfoRepository;
    @Autowired
    private UserAccountRepository userAccountRepository;

    private String adminToken;
    private String salesToken;
    private String salesLeadToken;
    private String warehouseToken;
    private long customerId;
    private long supplierId;
    private int importSequence;

    @BeforeEach
    void setUp() throws Exception {
        commissionDetailRepository.deleteAll();
        commissionSettlementRepository.deleteAll();
        commissionRuleRepository.deleteAll();
        orderAttachmentRepository.deleteAll();
        operationLogRepository.deleteAll();
        orderLineRepository.deleteAll();
        orderGroupRepository.deleteAll();
        invoiceInfoRepository.deleteAll();
        importErrorRepository.deleteAll();
        importBatchRepository.deleteAll();
        skuRepository.deleteAll();
        supplierRepository.deleteAll();
        customerRepository.deleteAll();

        syncTestUserSalesGroups();
        adminToken = loginAndGetToken("admin", "admin123");
        salesToken = loginAndGetToken("sales", "sales123");
        salesLeadToken = loginAndGetToken("sales_lead", "lead123");
        warehouseToken = loginAndGetToken("warehouse", "warehouse123");
        customerId = createCustomer();
        supplierId = createSupplier();
        createSku("10257270", "4214474015-10", "DOUBLE TAPE");
    }

    @Test
    void orderEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/orders/lines"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void canImportStandardOrderExcel() throws Exception {
        MockMultipartFile file = standardOrderFile("王伟昭", "10257270", "10", "145", "120");

        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0))
                .andExpect(jsonPath("$.batchNo").exists());

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].productId").value("10257270"))
                .andExpect(jsonPath("$.content[0].salesAmount").value(1450.0))
                .andExpect(jsonPath("$.content[0].status").value("ORDERED"));

        mockMvc.perform(get("/api/orders/groups")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].lineCount").value(1))
                .andExpect(jsonPath("$[0].summaryStatus").value("已订货"));
    }

    @Test
    void importOverwritesExistingLineWhenPoNumbersMatchExactly() throws Exception {
        MockMultipartFile firstFile = standardOrderFile("", "10257270", "10", "145", "120");
        mockMvc.perform(multipart("/api/orders/import").file(firstFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        MockMultipartFile secondFile = standardOrderFile("", "10257270", "3", "200", "150");
        mockMvc.perform(multipart("/api/orders/import").file(secondFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].quantity").value(3.0))
                .andExpect(jsonPath("$.content[0].salesPrice").value(200.0))
                .andExpect(jsonPath("$.content[0].salesAmount").value(600.0));
    }

    @Test
    void orderLineStatusSummaryCountsAllFilteredRowsNotCurrentPage() throws Exception {
        importOneLine("", "JY");
        long arrivedId = importOneLine("", "JY");
        long shippedId = importOneLine("", "JY");
        mockMvc.perform(post("/api/orders/lines/" + arrivedId + "/status")
                        .header("Authorization", "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ARRIVED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/orders/lines/" + shippedId + "/status")
                        .header("Authorization", "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ARRIVED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/orders/lines/" + shippedId + "/status")
                        .header("Authorization", "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/orders/lines")
                        .param("page", "0")
                        .param("size", "1")
                        .param("customerId", String.valueOf(customerId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.statusSummary.ordered").value(1))
                .andExpect(jsonPath("$.statusSummary.arrived").value(1))
                .andExpect(jsonPath("$.statusSummary.shipped").value(1));
    }

    @Test
    void canImportWhenStatusCostPriceAndSupplierAreBlank() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(buildImportRow(
                        "广州华星光电", "2026-06-01", "", "10257270", "DOUBLE TAPE",
                        "10", "145", "", "王伟昭", "4214474015-10", ""
                ))
        );

        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].status").value("ORDERED"))
                .andExpect(jsonPath("$.content[0].costPrice").value(nullValue()))
                .andExpect(jsonPath("$.content[0].supplierId").value(nullValue()))
                .andExpect(jsonPath("$.content[0].supplierName").value(""));
    }

    @Test
    void canImportOrderDateInSlashFormat() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(buildImportRow(
                        "广州华星光电", "2026/5/28", "", "10257270", "DOUBLE TAPE",
                        "10", "145", "120", "王伟昭", "4214474015-10", "广州唯奇电源"
                ))
        );

        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].orderDate").value("2026-05-28"));
    }

    @Test
    void listLinesCanFilterByOrderDateRange() throws Exception {
        MockMultipartFile mayFile = ExcelTestHelper.createWorkbook(
                "orders-may.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(buildImportRow(
                        "广州华星光电", "2026/5/28", "", "10257270", "DOUBLE TAPE",
                        "10", "145", "120", "王伟昭", "4214474015-10", "广州唯奇电源"
                ))
        );

        mockMvc.perform(multipart("/api/orders/import").file(mayFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1));

        mockMvc.perform(post("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "orderDate": "2026-06-15",
                                  "salesGroup": "JY",
                                  "poNo1": "4214474016",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 5,
                                  "salesPrice": 100,
                                  "costPrice": 80,
                                  "assignee": "王伟昭",
                                  "status": "ORDERED",
                                  "supplierId": %d
                                }
                                """.formatted(customerId, supplierId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/orders/lines")
                        .param("orderDateFrom", "2026-06-01")
                        .param("orderDateTo", "2026-06-30")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].orderDate").value("2026-06-15"));
    }

    @Test
    void listLinesCanFilterByInvoiceCompletionStatus() throws Exception {
        importOneLine("王伟昭");

        mockMvc.perform(get("/api/orders/lines")
                        .param("invoiceCompletionStatus", OrderLineInvoiceCompletion.NOT_INVOICED)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].invoiceCompletionStatus")
                        .value(OrderLineInvoiceCompletion.NOT_INVOICED));

        mockMvc.perform(get("/api/orders/lines")
                        .param("invoiceCompletionStatus", OrderLineInvoiceCompletion.COMPLETED)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listLinesShowsInvoicedQuantityFromInvoiceInfo() throws Exception {
        long lineId = importOneLine("王伟昭");
        MvcResult lineResult = mockMvc.perform(get("/api/orders/lines/" + lineId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        String poNo1 = JsonPath.read(lineResult.getResponse().getContentAsString(), "$.poNo1");

        mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-06-10T10:00:00",
                                  "orderNo": "%s",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 4,
                                  "salesAmount": 580,
                                  "invoiceDate": "2026-06-10"
                                }
                                """.formatted(poNo1)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-06-11T10:00:00",
                                  "orderNo": "%s",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 6,
                                  "salesAmount": 870,
                                  "invoiceDate": "2026-06-11"
                                }
                                """.formatted(poNo1)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/orders/lines/" + lineId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoicedQuantity").value(10.0))
                .andExpect(jsonPath("$.invoiceCompletionStatus")
                        .value(OrderLineInvoiceCompletion.COMPLETED));
    }

    @Test
    void listLinesCanFilterNotInvoicedWhenOrderNoVariantsAreEmpty() throws Exception {
        long lineId = importOneLine("王伟昭");
        OrderLine line = orderLineRepository.findById(lineId).orElseThrow();
        line.replaceImportedFields(
                line.getOrderGroupId(),
                line.getCustomerId(),
                line.getOrderDate(),
                null,
                null,
                "PO-ONLY-3",
                line.getCustomerPartNo(),
                line.getProductId(),
                line.getProductName(),
                line.getModel(),
                line.getBrand(),
                line.getQuantity(),
                line.getUnit(),
                line.getSalesPrice(),
                line.getCostPrice(),
                line.getSalesAmount(),
                line.getCostAmount(),
                line.getGrossProfit(),
                line.getAssignee(),
                line.getStatus(),
                line.getSupplierId(),
                line.getSkuId(),
                line.getRemarks(),
                line.getSalesGroup()
        );
        orderLineRepository.save(line);

        mockMvc.perform(get("/api/orders/lines")
                        .param("invoiceCompletionStatus", OrderLineInvoiceCompletion.NOT_INVOICED)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].invoiceCompletionStatus")
                        .value(OrderLineInvoiceCompletion.NOT_INVOICED));
    }

    @Test
    void importReportsErrorsForInvalidRows() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(buildImportRow(
                        "不存在客户", "2026-06-01", "", "999", "测试商品", "1", "10", "8", "王伟昭", "", ""
                ))
        );

        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(0))
                .andExpect(jsonPath("$.failCount").value(1))
                .andExpect(jsonPath("$.errors", hasSize(1)));
    }

    @Test
    void importReportsErrorWhenOrderDateIsMissing() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(buildImportRow(
                        "广州华星光电", "", "", "10257270", "DOUBLE TAPE", "10", "145", "120", "王伟昭", "", "广州唯奇电源"
                ))
        );

        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(0))
                .andExpect(jsonPath("$.failCount").value(1))
                .andExpect(jsonPath("$.errors[0].message").value("下单日期不能为空"));
    }

    @Test
    void importAcceptsSkuModelAtExpandedOrderLineLength() throws Exception {
        String customerName = customerRepository.findAll().get(0).getCustomerName();
        createSku("LONGMODEL", "LONG-PART", "LONG MODEL PRODUCT", "X".repeat(256));
        List<String> row = buildImportRow(
                customerName,
                "2026-06-01",
                "",
                "LONGMODEL",
                "",
                "10",
                "145",
                "120",
                "",
                "LONG-PART",
                ""
        );
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(row)
        );

        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));
    }

    @Test
    void importRejectsMoreThanOneThousandRows() throws Exception {
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < 1001; i++) {
            rows.add(buildImportRow(
                    "广州华星光电",
                    "2026-06-01",
                    "",
                    "10257270",
                    "DOUBLE TAPE",
                    "1",
                    "145",
                    "120",
                    "王伟昭",
                    "4214474015-10",
                    "广州唯奇电源"
            ));
        }
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                rows
        );

        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("订单导入一次最多支持 1000 行数据"));
    }

    @Test
    void canCreateOrderLineManually() throws Exception {
        mockMvc.perform(post("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "orderDate": "2026-06-02",
                                  "salesGroup": "JY",
                                  "poNo1": "4214474015",
                                  "productId": "10257270",
                                  "skuCode": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 5,
                                  "salesPrice": 145,
                                  "costPrice": 120,
                                  "assignee": "王伟昭",
                                  "status": "ORDERED",
                                  "supplierId": %d
                                }
                                """.formatted(customerId, supplierId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value("10257270"))
                .andExpect(jsonPath("$.skuCode").value("10257270"))
                .andExpect(jsonPath("$.quantity").value(5))
                .andExpect(jsonPath("$.salesAmount").value(725.0))
                .andExpect(jsonPath("$.status").value("ORDERED"));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("orderNo", "4214474015"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].poNo1").value("4214474015"));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("orderNo", "NOT-EXIST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void manualCreateRequiresSalesGroupPoAndSku() throws Exception {
        mockMvc.perform(post("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "orderDate": "2026-06-02",
                                  "productId": "10257270",
                                  "quantity": 5
                                }
                                """.formatted(customerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("采购组不能为空"));

        mockMvc.perform(post("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "orderDate": "2026-06-02",
                                  "salesGroup": "JY",
                                  "productId": "10257270",
                                  "quantity": 5
                                }
                                """.formatted(customerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("PO编号1、PO编号2、PO编号3至少填写一项"));

        mockMvc.perform(post("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "orderDate": "2026-06-02",
                                  "salesGroup": "JY",
                                  "poNo1": "4214474015",
                                  "productName": "未知商品",
                                  "quantity": 5
                                }
                                """.formatted(customerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择SKU商品资料（商品ID或客户料号）"));
    }

    @Test
    void salesCannotCreateLineForOtherSalesGroup() throws Exception {
        mockMvc.perform(post("/api/orders/lines")
                        .header("Authorization", "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "orderDate": "2026-06-02",
                                  "salesGroup": "LM",
                                  "poNo1": "4214474015",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 1,
                                  "assignee": "王伟昭"
                                }
                                """.formatted(customerId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void canListFilterAndViewOrderLineDetail() throws Exception {
        long lineId = importOneLine("王伟昭");

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("customerId", String.valueOf(customerId))
                        .param("productId", "10257270")
                        .param("status", "ORDERED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/orders/lines/" + lineId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("DOUBLE TAPE"))
                .andExpect(jsonPath("$.grossProfit").value(250.0));
    }

    @Test
    void canUpdateOrderLineAndWriteLogs() throws Exception {
        long lineId = importOneLine("王伟昭");

        mockMvc.perform(put("/api/orders/lines/" + lineId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignee": "方君玉",
                                  "supplierId": %d,
                                  "costPrice": 110.00,
                                  "unit": "卷",
                                  "remarks": "成本已调整"
                                }
                                """.formatted(supplierId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee").value("方君玉"))
                .andExpect(jsonPath("$.costAmount").value(1100.0))
                .andExpect(jsonPath("$.grossProfit").value(350.0));

        mockMvc.perform(get("/api/orders/lines/" + lineId + "/logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    void salesUpdateCannotChangeCostPrice() throws Exception {
        long lineId = importOneLine("王伟昭");

        mockMvc.perform(put("/api/orders/lines/" + lineId)
                        .header("Authorization", "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignee": "王伟昭",
                                  "supplierId": null,
                                  "costPrice": 1.00,
                                  "remarks": "销售只改备注"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.costPrice").doesNotExist())
                .andExpect(jsonPath("$.showSensitiveFields").value(false));

        mockMvc.perform(get("/api/orders/lines/" + lineId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.costPrice").value(120.0));
    }

    @Test
    void warehouseCanAdvanceOrderStatus() throws Exception {
        long lineId = importOneLine("王伟昭");

        mockMvc.perform(post("/api/orders/lines/" + lineId + "/status")
                        .header("Authorization", "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ARRIVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARRIVED"));

        mockMvc.perform(post("/api/orders/lines/" + lineId + "/status")
                        .header("Authorization", "Bearer " + warehouseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPED"));
    }

    @Test
    void salesCanCancelOrderLine() throws Exception {
        long lineId = importOneLine("王伟昭");

        mockMvc.perform(post("/api/orders/lines/" + lineId + "/status")
                        .header("Authorization", "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CUSTOMER_CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CUSTOMER_CANCELLED"))
                .andExpect(jsonPath("$.statusLabel").value("客户取消"));
    }

    @Test
    void cannotCancelOrderLineWithActiveInvoiceInfo() throws Exception {
        String poNo1 = "PO-CANCEL-BLOCKED";
        long lineId = importOneLineWithPo("王伟昭", poNo1);

        mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-06-10T10:00:00",
                                  "orderNo": "%s",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 10,
                                  "salesAmount": 1450,
                                  "invoiceDate": "2026-06-10"
                                }
                                """.formatted(poNo1)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/orders/lines/" + lineId + "/status")
                        .header("Authorization", "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CUSTOMER_CANCELLED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("已关联开票信息，请先取消开票信息再取消订单。"));
    }

    @Test
    void canCancelOrderLineAfterInvoiceInfoCancelled() throws Exception {
        String poNo1 = "PO-CANCEL-ALLOWED";
        long lineId = importOneLineWithPo("王伟昭", poNo1);

        MvcResult createResult = mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-06-10T10:00:00",
                                  "orderNo": "%s",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 10,
                                  "salesAmount": 1450,
                                  "invoiceDate": "2026-06-10"
                                }
                                """.formatted(poNo1)))
                .andExpect(status().isCreated())
                .andReturn();
        Integer invoiceId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/invoice-infos/" + invoiceId + "/cancel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/orders/lines/" + lineId + "/status")
                        .header("Authorization", "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CUSTOMER_CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CUSTOMER_CANCELLED"))
                .andExpect(jsonPath("$.statusLabel").value("客户取消"));
    }

    @Test
    void salesCannotPerformWarehouseStatusTransition() throws Exception {
        long lineId = importOneLine("王伟昭");
        mockMvc.perform(post("/api/orders/lines/" + lineId + "/status")
                        .header("Authorization", "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ARRIVED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void salesDataScopeLimitsVisibleLines() throws Exception {
        importOneLine("王伟昭", "JY");
        importOneLine("方君玉", "JY");
        importOneLine("方君玉", "LM");

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + salesToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + warehouseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)));
    }

    @Test
    void salesDashboardRecentLinesRespectDataScope() throws Exception {
        importOneLine("王伟昭", "JY");
        importOneLine("方君玉", "JY");
        importOneLine("方君玉", "LM");

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + salesToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentOrderLines", hasSize(2)));
    }

    @Test
    void canUploadDownloadAndDeleteAttachment() throws Exception {
        long lineId = importOneLine("王伟昭");
        MockMultipartFile attachment = new MockMultipartFile(
                "file",
                "contract.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "sample contract".getBytes()
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/orders/lines/" + lineId + "/attachments")
                        .file(attachment)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value("contract.txt"))
                .andReturn();

        Number attachmentIdNum = JsonPath.read(uploadResult.getResponse().getContentAsString(), "$.id");
        long attachmentId = attachmentIdNum.longValue();

        mockMvc.perform(get("/api/orders/lines/" + lineId + "/attachments")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fileName").value("contract.txt"));

        mockMvc.perform(get("/api/orders/lines/" + lineId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachmentCount").value(1));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].attachmentCount").value(1));

        mockMvc.perform(get("/api/orders/lines/" + lineId + "/attachments/" + attachmentId + "/download")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/orders/lines/" + lineId + "/attachments/" + attachmentId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsAttachmentLargerThanFiveMegabytes() throws Exception {
        long lineId = importOneLine("王伟昭");
        byte[] payload = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile attachment = new MockMultipartFile(
                "file",
                "large.bin",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                payload
        );

        mockMvc.perform(multipart("/api/orders/lines/" + lineId + "/attachments")
                        .file(attachment)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("附件大小不能超过5MB"));
    }

    @Test
    void canDownloadLatestOrderImportTemplate() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/orders/import/template")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
                .contains("%E8%AE%A2%E5%8D%95%E5%AF%BC%E5%85%A5%E6%A0%87%E5%87%86%E6%A8%A1%E6%9D%BF.xlsx");
        assertThat(readHeaderRow(result)).containsExactlyElementsOf(OrderLineLedgerColumns.IMPORT_HEADERS);
    }

    @Test
    void canExportOrderLines() throws Exception {
        importOneLine("王伟昭");

        MvcResult result = mockMvc.perform(get("/api/orders/lines/export")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
                .matches("attachment; filename\\*=UTF-8''\\d{14}\\.xlsx");
        List<String> headers = readHeaderRow(result);
        assertThat(headers).containsExactlyElementsOf(OrderLineLedgerColumns.TEMPLATE_HEADERS);
        assertThat(headers).containsSubsequence("附件", "备注", "供应商", "供应商联系人", "供应商联系方式", "提成人员");
        assertThat(headers).doesNotContain("销售提成1", "销售提成2", "销售提成3", "销售提成4", "销售提成5");
    }

    @Test
    void canExportSelectedOrderLines() throws Exception {
        long selectedId = importOneLine("王伟昭");
        importOneLine("王伟昭");

        MvcResult result = mockMvc.perform(get("/api/orders/lines/export")
                        .param("ids", String.valueOf(selectedId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            assertThat(workbook.getSheetAt(0).getLastRowNum()).isEqualTo(1);
        }
    }

    @Test
    void canDeleteSelectedOrderLines() throws Exception {
        long selectedId = importOneLine("王伟昭");
        long untouchedId = importOneLine("王伟昭");

        mockMvc.perform(delete("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[" + selectedId + "]}"))
                .andExpect(status().isOk());

        assertThat(orderLineRepository.existsById(selectedId)).isFalse();
        assertThat(orderLineRepository.existsById(untouchedId)).isTrue();
    }

    @Test
    void canPrintJyDeliveryNoteForSelectedOrderLines() throws Exception {
        long lineId = importOneLine("王伟昭", "JY");

        MvcResult result = mockMvc.perform(get("/api/orders/lines/delivery-note")
                        .param("ids", String.valueOf(lineId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            var sheet = workbook.getSheetAt(0);
            assertThat(sheet.getSheetName()).isEqualTo("打印");
            assertThat(sheet.getRow(4).getCell(1).getStringCellValue()).contains("广州华星光电");
            assertThat(sheet.getRow(4).getCell(6).getStringCellValue()).isBlank();
            assertThat(sheet.getRow(4).getCell(7).getStringCellValue()).isBlank();
            assertThat(sheet.getRow(5).getCell(1).getStringCellValue()).isEqualTo("联系人：张经理");
            assertThat(sheet.getRow(6).getCell(1).getStringCellValue()).isEqualTo("地址：广州市黄埔区科学城光谱中路1号");
            assertThat(sheet.getRow(14).getCell(2).getStringCellValue()).isEqualTo("钟智超");
            assertThat(sheet.getRow(8).getCell(2).getStringCellValue()).isEqualTo("DOUBLE TAPE");
        }
    }

    @Test
    void printDeliveryNoteRejectsMixedSalesGroups() throws Exception {
        long jyLineId = importOneLine("王伟昭", "JY");
        long otherLineId = importOneLine("王伟昭", "OTHER");

        mockMvc.perform(get("/api/orders/lines/delivery-note")
                        .param("ids", String.valueOf(jyLineId), String.valueOf(otherLineId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("选择的数据采购组不同，不允许打印送货单"));
    }

    @Test
    void salesExportDoesNotContainSensitiveColumns() throws Exception {
        importOneLine("王伟昭");

        MvcResult result = mockMvc.perform(get("/api/orders/lines/export")
                        .header("Authorization", "Bearer " + salesToken))
                .andExpect(status().isOk())
                .andReturn();

        List<String> headers = readHeaderRow(result);
        assertThat(String.join(",", headers)).doesNotContain("成本未税");
        assertThat(String.join(",", headers)).doesNotContain("毛利润");
    }

    private List<String> readHeaderRow(MvcResult result) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            var header = workbook.getSheetAt(0).getRow(0);
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < header.getLastCellNum(); i++) {
                headers.add(header.getCell(i).getStringCellValue());
            }
            return headers;
        }
    }

    private void syncTestUserSalesGroups() {
        userAccountRepository.findByUsername("sales").ifPresent(user -> {
            user.updateProfile(user.getDisplayName(), user.getRole(), user.getAssigneeName(), "JY");
            userAccountRepository.save(user);
        });
        userAccountRepository.findByUsername("sales_lead").ifPresent(user -> {
            user.updateProfile(user.getDisplayName(), user.getRole(), user.getAssigneeName(), "JY");
            userAccountRepository.save(user);
        });
        userAccountRepository.findByUsername("warehouse").ifPresent(user -> {
            user.updateProfile(user.getDisplayName(), user.getRole(), user.getAssigneeName(), "JY");
            userAccountRepository.save(user);
        });
    }

    private long importOneLine(String assignee) throws Exception {
        return importOneLine(assignee, "JY");
    }

    private long importOneLineWithPo(String assignee, String poNo1) throws Exception {
        return importOneLineWithPo(assignee, "JY", poNo1);
    }

    private long importOneLineWithPo(String assignee, String salesGroup, String poNo1) throws Exception {
        MockMultipartFile file = standardOrderFileWithPo(
                assignee,
                "10257270",
                "10",
                "145",
                "120",
                salesGroup,
                poNo1
        );
        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/orders/lines")
                        .param("orderNo", poNo1)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.content[0].id");
        return id.longValue();
    }

    private long importOneLine(String assignee, String salesGroup) throws Exception {
        MockMultipartFile file = standardOrderFileWithPo(
                assignee,
                "10257270",
                "10",
                "145",
                "120",
                salesGroup,
                "PO-AUTO-" + (++importSequence)
        );
        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.content[0].id");
        return id.longValue();
    }

    private MockMultipartFile standardOrderFile(
            String assignee,
            String productId,
            String quantity,
            String salesPrice,
            String costPrice
    ) throws Exception {
        return standardOrderFile(assignee, productId, quantity, salesPrice, costPrice, "");
    }

    private MockMultipartFile standardOrderFile(
            String assignee,
            String productId,
            String quantity,
            String salesPrice,
            String costPrice,
            String salesGroup
    ) throws Exception {
        return standardOrderFileWithPo(assignee, productId, quantity, salesPrice, costPrice, salesGroup, "PO-TEST-1");
    }

    private MockMultipartFile standardOrderFileWithPo(
            String assignee,
            String productId,
            String quantity,
            String salesPrice,
            String costPrice,
            String salesGroup,
            String poNo1
    ) throws Exception {
        String customerName = customerRepository.findAll().get(0).getCustomerName();
        List<String> row = buildImportRow(
                customerName, "2026-06-01", salesGroup, productId, "DOUBLE TAPE", quantity, salesPrice, costPrice, assignee, "4214474015-10", ""
        );
        setColumnByField(row, "poNo1", poNo1);
        setColumnByField(row, "poNo3", poNo1);
        return ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(row)
        );
    }

    private List<String> buildImportRow(
            String customer,
            String orderDate,
            String salesGroup,
            String productId,
            String productName,
            String quantity,
            String salesPrice,
            String costPrice,
            String assignee,
            String customerPartNo,
            String supplier
    ) {
        List<String> row = new ArrayList<>();
        for (String ignored : OrderLineLedgerColumns.IMPORT_HEADERS) {
            row.add("");
        }
        setColumn(row, "客户", customer);
        setColumn(row, "下单日期", orderDate);
        setColumn(row, "采购组", salesGroup);
        setColumn(row, "PO编号1", "PO-TEST-1");
        setColumn(row, "客户料号Code", customerPartNo);
        setColumn(row, "商品ID", productId);
        setColumn(row, "商品名称", productName);
        setColumn(row, "商品型号", "1250;绿");
        setColumn(row, "品牌", "3M");
        setColumn(row, "订单数量", quantity);
        setColumn(row, "单位", "卷");
        setColumn(row, "销售未税单价", salesPrice);
        setColumn(row, "成本未税单价", costPrice);
        setColumn(row, "销售负责人", assignee);
        setColumn(row, "供应商", supplier);
        return row;
    }

    private void setColumn(List<String> row, String header, String value) {
        int index = OrderLineLedgerColumns.IMPORT_HEADERS.indexOf(header);
        if (index >= 0) {
            row.set(index, value);
        }
    }

    private void setColumnByField(List<String> row, String field, String value) {
        for (int i = 0; i < OrderLineLedgerColumns.IMPORT_HEADERS.size(); i++) {
            String header = OrderLineLedgerColumns.IMPORT_HEADERS.get(i);
            if (field.equals(OrderLineLedgerColumns.canonicalField(header))) {
                row.set(i, value);
                return;
            }
        }
    }

    private long createCustomer() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "CSOT-MRO",
                                  "customerName": "广州华星光电",
                                  "aliases": ["华星光电"],
                                  "department": "",
                                  "orderer": "",
                                  "procurementContact": "",
                                  "contactAddress": "广州市黄埔区科学城光谱中路1号",
                                  "contactPerson": "张经理",
                                  "status": "ACTIVE",
                                  "remarks": ""
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long createSupplier() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/suppliers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierName": "广州唯奇电源",
                                  "contactPerson": "李工",
                                  "contactInfo": "",
                                  "mainCategory": "",
                                  "status": "ACTIVE",
                                  "remarks": ""
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private void createSku(String productId, String partNo, String name) throws Exception {
        createSku(productId, partNo, name, "1250");
    }

    private void createSku(String productId, String partNo, String name, String model) throws Exception {
        mockMvc.perform(post("/api/skus")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "productId": "%s",
                                  "customerPartNo": "%s",
                                  "customerDescription": "",
                                  "productName": "%s",
                                  "model": "%s",
                                  "brand": "3M",
                                  "unit": "EA",
                                  "commissionPersonnel": "",
                                  "salesCount": 0,
                                  "salesUntaxedTotal": null
                                }
                                """.formatted(customerId, productId, partNo, name, model)))
                .andExpect(status().isCreated());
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
