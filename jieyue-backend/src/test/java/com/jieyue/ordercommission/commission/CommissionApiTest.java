package com.jieyue.ordercommission.commission;

import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.importbatch.ImportBatchRepository;
import com.jieyue.ordercommission.importbatch.ImportErrorRepository;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoRepository;
import com.jieyue.ordercommission.order.OperationLogRepository;
import com.jieyue.ordercommission.order.OrderAttachmentRepository;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineLedgerColumns;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.order.OrderLineStatus;
import com.jieyue.ordercommission.sku.SkuCommissionRateRepository;
import com.jieyue.ordercommission.sku.SkuRepository;
import com.jieyue.ordercommission.supplier.SupplierRepository;
import com.jieyue.ordercommission.support.ExcelTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CommissionApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private SkuRepository skuRepository;
    @Autowired
    private SkuCommissionRateRepository skuCommissionRateRepository;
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
    private InvoiceInfoRepository invoiceInfoRepository;

    private String adminToken;
    private long customerId;

    @BeforeEach
    void setUp() throws Exception {
        invoiceInfoRepository.deleteAll();
        orderAttachmentRepository.deleteAll();
        operationLogRepository.deleteAll();
        orderLineRepository.deleteAll();
        orderGroupRepository.deleteAll();
        importErrorRepository.deleteAll();
        importBatchRepository.deleteAll();
        skuCommissionRateRepository.deleteAll();
        skuRepository.deleteAll();
        supplierRepository.deleteAll();
        customerRepository.deleteAll();

        adminToken = loginAndGetToken("admin", "admin123");
        customerId = createCustomer();
        createSupplier();
        createSku();
        seedOrderLineAndInvoiceInfo();
    }

    @Test
    void canQueryCommissionReportByOrderMonth() throws Exception {
        mockMvc.perform(get("/api/commission/report")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("month", "2026-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderMonth").value("2026-06"))
                .andExpect(jsonPath("$.orderMonthFrom").value("2026-06"))
                .andExpect(jsonPath("$.orderMonthTo").value("2026-06"))
                .andExpect(jsonPath("$.totalInvoicedAmount").value(1450.0))
                .andExpect(jsonPath("$.totalCommission").value(145.0))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].assignee").value("王伟昭"))
                .andExpect(jsonPath("$.details[0].salesGroup").value("JY"))
                .andExpect(jsonPath("$.details[0].orderCount").value(1))
                .andExpect(jsonPath("$.details[0].orderAmount").value(1450.0))
                .andExpect(jsonPath("$.details[0].invoicedAmount").value(1450.0))
                .andExpect(jsonPath("$.details[0].commissionAmount").value(145.0));

        mockMvc.perform(get("/api/commission/report/export")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("month", "2026-06"))
                .andExpect(status().isOk());
    }

    @Test
    void splitsCommissionReportByOrderSalesGroup() throws Exception {
        seedSecondOrderLineForLmGroup();

        mockMvc.perform(get("/api/commission/report")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("month", "2026-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInvoicedAmount").value(2450.0))
                .andExpect(jsonPath("$.totalCommission").value(245.0))
                .andExpect(jsonPath("$.details", hasSize(2)))
                .andExpect(jsonPath("$..details[?(@.salesGroup == 'JY')].commissionAmount").value(145.0))
                .andExpect(jsonPath("$..details[?(@.salesGroup == 'LM')].commissionAmount").value(100.0));
    }

    @Test
    void excludesCustomerCancelledOrdersFromCommissionReport() throws Exception {
        OrderLine orderLine = orderLineRepository.findAll().stream()
                .filter(line -> "PO-COMM-1".equals(line.getPoNo1()))
                .findFirst()
                .orElseThrow();
        orderLine.updateStatus(OrderLineStatus.CUSTOMER_CANCELLED);
        orderLineRepository.save(orderLine);

        mockMvc.perform(get("/api/commission/report")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("month", "2026-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInvoicedAmount").value(0.0))
                .andExpect(jsonPath("$.totalCommission").value(0.0))
                .andExpect(jsonPath("$.details", hasSize(0)));
    }

    private void seedSecondOrderLineForLmGroup() throws Exception {
        MockMultipartFile orderFile = ExcelTestHelper.createWorkbook(
                "orders-lm.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(buildImportRow(
                        "广州华星光电", "2026-06-02", "LM", "PO-COMM-2", "10257270", "DOUBLE TAPE",
                        "5", "200", "", "王伟昭", "4214474015-10", ""
                ))
        );
        mockMvc.perform(multipart("/api/orders/import").file(orderFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-06-11T10:00:00",
                                  "orderNo": "PO-COMM-2",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 5,
                                  "salesAmount": 1000,
                                  "invoiceDate": "2026-06-11"
                                }
                                """))
                .andExpect(status().isCreated());
    }

    private void seedOrderLineAndInvoiceInfo() throws Exception {
        MockMultipartFile orderFile = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                OrderLineLedgerColumns.IMPORT_HEADERS,
                List.of(buildImportRow(
                        "广州华星光电", "2026-06-01", "JY", "PO-COMM-1", "10257270", "DOUBLE TAPE",
                        "10", "145", "", "王伟昭", "4214474015-10", ""
                ))
        );
        mockMvc.perform(multipart("/api/orders/import").file(orderFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-06-10T10:00:00",
                                  "orderNo": "PO-COMM-1",
                                  "productId": "10257270",
                                  "productName": "DOUBLE TAPE",
                                  "quantity": 10,
                                  "salesAmount": 1450,
                                  "invoiceDate": "2026-06-10"
                                }
                                """))
                .andExpect(status().isCreated());
    }

    private void createSku() throws Exception {
        mockMvc.perform(post("/api/skus")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "productId": "10257270",
                                  "customerPartNo": "4214474015-10",
                                  "customerDescription": "胶带",
                                  "productName": "DOUBLE TAPE",
                                  "model": "",
                                  "brand": "3M",
                                  "unit": "卷",
                                  "commissionPersonnel": "王伟昭",
                                  "salesCount": 0,
                                  "salesUntaxedTotal": null,
                                  "commissionRates": [
                                    {"beneficiary": "王伟昭", "rate": 0.10, "sortOrder": 1}
                                  ]
                                }
                                """.formatted(customerId)))
                .andExpect(status().isCreated());
    }

    private List<String> buildImportRow(
            String customer,
            String orderDate,
            String salesGroup,
            String poNo1,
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
        setColumn(row, "PO编号1", poNo1);
        setColumn(row, "客户料号Code", customerPartNo);
        setColumn(row, "商品ID", productId);
        setColumn(row, "订单数量", quantity);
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

    private long createCustomer() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "CSOT-MRO",
                                  "customerName": "广州华星光电",
                                  "aliases": [],
                                  "department": "",
                                  "orderer": "",
                                  "procurementContact": "",
                                  "contactAddress": "",
                                  "contactPerson": "",
                                  "status": "ACTIVE",
                                  "remarks": ""
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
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
        return ((Number) com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }
}
