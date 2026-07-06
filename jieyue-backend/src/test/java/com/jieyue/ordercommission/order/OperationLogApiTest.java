package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.customer.CustomerRepository;
import com.jieyue.ordercommission.importbatch.ImportBatchRepository;
import com.jieyue.ordercommission.importbatch.ImportErrorRepository;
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

import java.util.List;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OperationLogApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private OperationLogRepository operationLogRepository;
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
    private ImportBatchRepository importBatchRepository;
    @Autowired
    private ImportErrorRepository importErrorRepository;

    private String adminToken;
    private String salesToken;

    @BeforeEach
    void setUp() throws Exception {
        operationLogRepository.deleteAll();
        skuCommissionRateRepository.deleteAll();
        orderLineRepository.deleteAll();
        orderGroupRepository.deleteAll();
        importErrorRepository.deleteAll();
        importBatchRepository.deleteAll();
        skuRepository.deleteAll();
        supplierRepository.deleteAll();
        customerRepository.deleteAll();

        adminToken = login("admin", "admin123");
        salesToken = login("sales", "sales123");
    }

    @Test
    void adminCanListOperationLogsAfterCreatingCustomer() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "LOG-001",
                                  "customerName": "日志测试客户",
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
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/operation-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].entityTypeLabel").value("客户基础资料"))
                .andExpect(jsonPath("$.content[0].actionLabel").value("新增"));
    }

    @Test
    void adminCanLoadFilterOptions() throws Exception {
        mockMvc.perform(get("/api/operation-logs/filter-options")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].label").value("订单行台账"))
                .andExpect(jsonPath("$.modules[?(@.label=='客户基础资料')]").exists())
                .andExpect(jsonPath("$.modules[?(@.label=='提成结算')]").doesNotExist())
                .andExpect(jsonPath("$.actions[0].label").value("新增"));
    }

    @Test
    void salesUserCannotListOperationLogs() throws Exception {
        mockMvc.perform(get("/api/operation-logs")
                        .header("Authorization", "Bearer " + salesToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("无权查看操作日志"));
    }

    @Test
    void orderImportWritesOperationLog() throws Exception {
        createCustomer();
        createSupplier();
        createSku();

        MockMultipartFile orderFile = ExcelTestHelper.createWorkbook(
                "orders.xlsx",
                List.of("客户", "下单日期", "PO编号1", "PO编号2", "PO编号3", "客户料号", "商品ID", "商品名称",
                        "型号", "品牌", "数量", "单位", "销售价", "成本价", "担当", "现况", "供应商", "备注"),
                List.of(
                        List.of("日志测试客户", "2026-06-01", "PO-LOG-1", "", "", "4214474015-10", "10257270",
                                "DOUBLE TAPE", "", "3M", "10", "卷", "145", "120", "王伟昭", "", "广州唯奇电源", "")
                )
        );
        mockMvc.perform(multipart("/api/orders/import").file(orderFile)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/operation-logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("action", "IMPORT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].actionLabel").value("导入"));
    }

    private void createCustomer() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "CSOT-MRO",
                                  "customerName": "日志测试客户",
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
                .andExpect(status().isCreated());
    }

    private void createSupplier() throws Exception {
        mockMvc.perform(post("/api/suppliers")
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
                .andExpect(status().isCreated());
    }

    private void createSku() throws Exception {
        MvcResult customerResult = mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        Number customerIdNum = com.jayway.jsonpath.JsonPath.read(
                customerResult.getResponse().getContentAsString(), "$.content[0].id");
        long customerId = customerIdNum.longValue();

        MvcResult supplierResult = mockMvc.perform(get("/api/suppliers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        Number supplierIdNum = com.jayway.jsonpath.JsonPath.read(
                supplierResult.getResponse().getContentAsString(), "$.content[0].id");
        long supplierId = supplierIdNum.longValue();

        MvcResult skuResult = mockMvc.perform(post("/api/skus")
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
                .andExpect(status().isCreated())
                .andReturn();
        Number skuId = com.jayway.jsonpath.JsonPath.read(
                skuResult.getResponse().getContentAsString(), "$.id");
        skuCommissionRateRepository.save(new com.jieyue.ordercommission.sku.SkuCommissionRate(
                skuId.longValue(), "销售提成A", new java.math.BigDecimal("0.10"), 1));
        skuCommissionRateRepository.save(new com.jieyue.ordercommission.sku.SkuCommissionRate(
                skuId.longValue(), "销售提成B", new java.math.BigDecimal("0.02"), 2));
    }

    private String login(String username, String password) throws Exception {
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
