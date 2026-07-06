package com.jieyue.ordercommission.order;

import com.jayway.jsonpath.JsonPath;
import com.jieyue.ordercommission.commission.CommissionDetailRepository;
import com.jieyue.ordercommission.commission.CommissionRuleRepository;
import com.jieyue.ordercommission.commission.CommissionSettlementRepository;
import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.importbatch.ImportBatchRepository;
import com.jieyue.ordercommission.importbatch.ImportErrorRepository;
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

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InvoiceApiTest {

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

    private String adminToken;
    private long customerId;
    private long supplierId;

    @BeforeEach
    void setUp() throws Exception {
        commissionDetailRepository.deleteAll();
        commissionSettlementRepository.deleteAll();
        commissionRuleRepository.deleteAll();
        orderAttachmentRepository.deleteAll();
        operationLogRepository.deleteAll();
        orderLineRepository.deleteAll();
        orderGroupRepository.deleteAll();
        importErrorRepository.deleteAll();
        importBatchRepository.deleteAll();
        skuRepository.deleteAll();
        supplierRepository.deleteAll();
        customerRepository.deleteAll();

        adminToken = loginAndGetToken("admin", "admin123");
        customerId = createCustomer();
        supplierId = createSupplier();
        createSku();
        importOrderLine();
        advanceToShipped();
    }

    @Test
    void canImportInvoiceAndMatchOrderLine() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "invoice.xlsx",
                List.of("客户", "PO编号1", "PO编号2", "PO编号3", "商品ID", "数量", "开票日期", "开票金额"),
                List.of(List.of("广州华星光电", "PO-INV-1", "", "", "10257270", "10", "2026-06-15", "1450"))
        );

        mockMvc.perform(multipart("/api/invoices/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("SHIPPED"))
                .andExpect(jsonPath("$.content[0].invoiceAmount").value(1450.0));
    }

    @Test
    void invoiceImportReportsDuplicateCandidates() throws Exception {
        importDuplicatePendingInvoiceLines();
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "invoice.xlsx",
                List.of("客户", "PO编号1", "PO编号2", "PO编号3", "商品ID", "数量", "开票日期", "开票金额"),
                List.of(List.of("广州华星光电", "PO-DUP-MATCH", "", "", "10257270", "10", "2026-06-15", "1450"))
        );

        mockMvc.perform(multipart("/api/invoices/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.failCount").value(1))
                .andExpect(jsonPath("$.errors", hasSize(1)));
    }

    @Test
    void invoiceImportReportsQuantityMismatch() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "invoice.xlsx",
                List.of("客户", "PO编号1", "PO编号2", "PO编号3", "商品ID", "数量", "开票日期", "开票金额"),
                List.of(List.of("广州华星光电", "PO-INV-1", "", "", "10257270", "99", "2026-06-15", "1450"))
        );

        mockMvc.perform(multipart("/api/invoices/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.failCount").value(1));
    }

    private void importOrderLine() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                List.of("客户", "下单日期", "PO编号1", "PO编号2", "PO编号3", "客户料号", "商品ID", "商品名称",
                        "型号", "品牌", "数量", "单位", "销售价", "成本价", "担当", "现况", "供应商", "备注"),
                List.of(
                        List.of("广州华星光电", "2026-06-01", "PO-INV-1", "", "", "4214474015-10", "10257270",
                                "DOUBLE TAPE", "", "3M", "10", "卷", "145", "120", "王伟昭", "", "广州唯奇电源", "")
                )
        );
        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    private void importDuplicatePendingInvoiceLines() throws Exception {
        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "orders2.xlsx",
                List.of("客户", "下单日期", "PO编号1", "PO编号2", "PO编号3", "客户料号", "商品ID", "商品名称",
                        "型号", "品牌", "数量", "单位", "销售价", "成本价", "担当", "现况", "供应商", "备注"),
                List.of(
                        List.of("广州华星光电", "2026-06-02", "PO-DUP-MATCH", "", "", "4214474015-10", "10257270",
                                "DOUBLE TAPE", "", "3M", "10", "卷", "145", "120", "王伟昭", "", "广州唯奇电源", ""),
                        List.of("广州华星光电", "2026-06-03", "PO-DUP-MATCH", "", "", "4214474015-10", "10257270",
                                "DOUBLE TAPE", "", "3M", "10", "卷", "145", "120", "王伟昭", "", "广州唯奇电源", "")
                )
        );
        mockMvc.perform(multipart("/api/orders/import").file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(2));

        for (int i = 0; i < 2; i++) {
            MvcResult result = mockMvc.perform(get("/api/orders/lines")
                            .header("Authorization", "Bearer " + adminToken)
                            .param("productId", "10257270"))
                    .andExpect(status().isOk())
                    .andReturn();
            Number lineIdNum = JsonPath.read(result.getResponse().getContentAsString(), "$.content[" + i + "].id");
            advanceLineToShipped(lineIdNum.longValue());
        }
    }

    private void advanceToShipped() throws Exception {
        long lineId = getFirstLineId();
        transition(lineId, "ARRIVED");
        transition(lineId, "SHIPPED");
    }

    private void advanceLineToShipped(long lineId) throws Exception {
        transition(lineId, "ARRIVED");
        transition(lineId, "SHIPPED");
    }

    private long getFirstLineId() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/orders/lines")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.content[0].id");
        return id.longValue();
    }

    private void transition(long lineId, String status) throws Exception {
        mockMvc.perform(post("/api/orders/lines/" + lineId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"" + status + "\"}"))
                .andExpect(status().isOk());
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
                                  "salesUntaxedTotal": null
                                }
                                """.formatted(customerId)))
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
