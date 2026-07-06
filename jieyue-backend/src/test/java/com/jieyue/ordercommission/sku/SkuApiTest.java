package com.jieyue.ordercommission.sku;

import com.jayway.jsonpath.JsonPath;
import com.jieyue.ordercommission.order.OrderGroup;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.order.OrderLineStatus;
import com.jieyue.ordercommission.order.SettlementStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SkuApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private com.jieyue.ordercommission.customer.CustomerRepository customerRepository;

    @Autowired
    private SkuCommissionRateRepository skuCommissionRateRepository;

    @Autowired
    private SkuRepository skuRepository;

    @Autowired
    private OrderLineRepository orderLineRepository;

    @Autowired
    private OrderGroupRepository orderGroupRepository;

    private String token;
    private long customerId;

    @BeforeEach
    void setUp() throws Exception {
        orderLineRepository.deleteAll();
        orderGroupRepository.deleteAll();
        skuCommissionRateRepository.deleteAll();
        skuRepository.deleteAll();
        customerRepository.deleteAll();
        token = loginAndGetToken("admin", "admin123");
        customerId = createCustomer();
    }

    @Test
    void adminCanCreateSku() throws Exception {
        mockMvc.perform(post("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(skuPayload("10257270", "4214474015-10", "DOUBLE TAPE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value("10257270"))
                .andExpect(jsonPath("$.customerPartNo").value("4214474015-10"))
                .andExpect(jsonPath("$.productName").value("DOUBLE TAPE"))
                .andExpect(jsonPath("$.commissionPersonnel").value("王伟昭"))
                .andExpect(jsonPath("$.salesCount").value(0))
                .andExpect(jsonPath("$.salesUntaxedTotal").value(nullValue()))
                .andExpect(jsonPath("$.operationTime").exists())
                .andExpect(jsonPath("$.commissionRates[0].beneficiary").value("王伟昭"))
                .andExpect(jsonPath("$.commissionRates[0].rate").value(0.10));
    }

    @Test
    void canSearchSkuByCustomerProductIdAndPartNo() throws Exception {
        createSku("10257270", "4214474015-10", "DOUBLE TAPE");
        createSku("11272318", "KQ2H06-08A", "动力缸", "CYL-01", "SMC");

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("customerId", String.valueOf(customerId))
                        .param("productId", "10257270"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("partNo", "KQ2H06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].productName").value("动力缸"));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("productName", "DOUBLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].productId").value("10257270"));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("model", "CYL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].productId").value("11272318"));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("brand", "SMC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].productName").value("动力缸"));
    }

    @Test
    void rejectsMoreThanTenCommissionRates() throws Exception {
        mockMvc.perform(post("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "productId": "SKU-MAX-RATES",
                                  "customerPartNo": "PART-MAX-RATES",
                                  "customerDescription": "提成上限测试",
                                  "productName": "提成上限商品",
                                  "model": "",
                                  "brand": "",
                                  "unit": "个",
                                  "commissionRates": [
                                    {"beneficiary": "人员1", "rate": 0.01, "sortOrder": 1},
                                    {"beneficiary": "人员2", "rate": 0.01, "sortOrder": 2},
                                    {"beneficiary": "人员3", "rate": 0.01, "sortOrder": 3},
                                    {"beneficiary": "人员4", "rate": 0.01, "sortOrder": 4},
                                    {"beneficiary": "人员5", "rate": 0.01, "sortOrder": 5},
                                    {"beneficiary": "人员6", "rate": 0.01, "sortOrder": 6},
                                    {"beneficiary": "人员7", "rate": 0.01, "sortOrder": 7},
                                    {"beneficiary": "人员8", "rate": 0.01, "sortOrder": 8},
                                    {"beneficiary": "人员9", "rate": 0.01, "sortOrder": 9},
                                    {"beneficiary": "人员10", "rate": 0.01, "sortOrder": 10},
                                    {"beneficiary": "人员11", "rate": 0.01, "sortOrder": 11}
                                  ]
                                }
                                """.formatted(customerId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("提成人员最多支持10条"));
    }

    @Test
    void canDeleteSelectedSkus() throws Exception {
        long skuId = createSku("10257270", "4214474015-10", "DOUBLE TAPE");

        mockMvc.perform(delete("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ids":[%d]}
                                """.formatted(skuId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("productId", "10257270"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
        org.assertj.core.api.Assertions.assertThat(skuCommissionRateRepository.findBySkuIdOrderBySortOrderAsc(skuId)).isEmpty();
    }

    @Test
    void duplicateSkuIsRejected() throws Exception {
        createSku("10257270", "PART-A", "商品A");

        mockMvc.perform(post("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(skuPayload("10257270", "PART-A", "商品B")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("SKU已存在"));
    }

    @Test
    void matchByCustomerAndProductId() throws Exception {
        createSku("10257270", "4214474015-10", "DOUBLE TAPE");

        mockMvc.perform(post("/api/skus/match")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"productId":"10257270","customerPartNo":""}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matched").value(true))
                .andExpect(jsonPath("$.sku.productName").value("DOUBLE TAPE"));
    }

    @Test
    void matchByCustomerAndPartNoWhenProductIdEmpty() throws Exception {
        mockMvc.perform(post("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(skuPayload("", "4214474015-10", "仅料号SKU")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/skus/match")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"productId":"","customerPartNo":"4214474015-10"}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matched").value(true))
                .andExpect(jsonPath("$.sku.productName").value("仅料号SKU"));
    }

    @Test
    void skuSalesStatsAggregatedFromMatchingOrderLines() throws Exception {
        createSku("10257270", "4214474015-10", "DOUBLE TAPE");
        seedOrderLine("4214474015-10", "10257270", new BigDecimal("500.0000"));
        seedOrderLine("4214474015-10", "10257270", new BigDecimal("300.0000"));
        seedOrderLine("OTHER-PART", "10257270", new BigDecimal("999.0000"));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("productId", "10257270"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].salesCount").value(2))
                .andExpect(jsonPath("$.content[0].salesUntaxedTotal").value(800.0));
    }

    @Test
    void skuSalesStatsMatchWhenOnlyProductIdIsSet() throws Exception {
        createSku("10257270", "", "仅商品ID SKU");
        seedOrderLine(null, "10257270", new BigDecimal("120.0000"));
        seedOrderLine(null, "10257270", new BigDecimal("80.0000"));
        seedOrderLine("PART-ONLY", "10257270", new BigDecimal("999.0000"));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("productId", "10257270"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].salesCount").value(2))
                .andExpect(jsonPath("$.content[0].salesUntaxedTotal").value(200.0));
    }

    @Test
    void skuSalesStatsMatchWhenOnlyCustomerPartNoIsSet() throws Exception {
        createSku("", "4214474015-10", "仅料号 SKU");
        seedOrderLine("4214474015-10", null, new BigDecimal("150.0000"));
        seedOrderLine("4214474015-10", null, new BigDecimal("50.0000"));
        seedOrderLine("4214474015-10", "10257270", new BigDecimal("999.0000"));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("partNo", "4214474015"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].salesCount").value(2))
                .andExpect(jsonPath("$.content[0].salesUntaxedTotal").value(200.0));
    }

    @Test
    void disabledSkuCannotBeMatched() throws Exception {
        long skuId = createSku("99999999", "DISABLED-PART", "停用SKU");
        Sku sku = skuRepository.findById(skuId).orElseThrow();
        sku.updateStatus(SkuStatus.DISABLED);
        skuRepository.save(sku);

        mockMvc.perform(post("/api/skus/match")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"productId":"99999999","customerPartNo":""}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matched").value(false))
                .andExpect(jsonPath("$.reason").value("SKU已停用，不能用于匹配"));
    }

    @Test
    void skuSalesStatsExcludeCancelledOrders() throws Exception {
        createSku("10257270", "4214474015-10", "DOUBLE TAPE");
        seedOrderLine("4214474015-10", "10257270", new BigDecimal("100.0000"), OrderLineStatus.ORDERED);
        seedOrderLine("4214474015-10", "10257270", new BigDecimal("50.0000"), OrderLineStatus.CUSTOMER_CANCELLED);

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("productId", "10257270"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].salesCount").value(1))
                .andExpect(jsonPath("$.content[0].salesUntaxedTotal").value(100.0));
    }

    private void seedOrderLine(String customerPartNo, String productId, BigDecimal salesAmount) {
        seedOrderLine(customerPartNo, productId, salesAmount, OrderLineStatus.ORDERED);
    }

    private void seedOrderLine(
            String customerPartNo,
            String productId,
            BigDecimal salesAmount,
            OrderLineStatus status
    ) {
        OrderGroup group = orderGroupRepository.save(new OrderGroup(
                customerId,
                LocalDate.of(2026, 6, 1),
                "王伟昭",
                "JY",
                1,
                salesAmount,
                "无"
        ));
        orderLineRepository.save(new OrderLine(
                group.getId(),
                customerId,
                LocalDate.of(2026, 6, 1),
                "PO-001",
                "",
                "",
                customerPartNo,
                productId,
                "DOUBLE TAPE",
                null,
                null,
                BigDecimal.ONE,
                "卷",
                salesAmount,
                null,
                salesAmount,
                null,
                null,
                "王伟昭",
                status,
                null,
                null,
                null,
                new BigDecimal("0.13"),
                SettlementStatus.UNSETTLED,
                "JY"
        ));
    }

    private long createCustomer() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + token)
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

    private long createSku(String productId, String partNo, String name) throws Exception {
        return createSku(productId, partNo, name, "1250;绿", "3M");
    }

    private long createSku(String productId, String partNo, String name, String model, String brand) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(skuPayload(productId, partNo, name, model, brand)))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private String skuPayload(String productId, String partNo, String name) {
        return skuPayload(productId, partNo, name, "1250;绿", "3M");
    }

    private String skuPayload(String productId, String partNo, String name, String model, String brand) {
        return """
                {
                  "customerId": %d,
                  "productId": "%s",
                  "customerPartNo": "%s",
                  "customerDescription": "客户描述示例",
                  "productName": "%s",
                  "model": "%s",
                  "brand": "%s",
                  "unit": "卷",
                  "salesCount": 5,
                  "salesUntaxedTotal": 725.00,
                  "commissionRates": [
                    {"beneficiary": "王伟昭", "rate": 0.10, "sortOrder": 1}
                  ]
                }
                """.formatted(customerId, productId, partNo, name, model, brand);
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
