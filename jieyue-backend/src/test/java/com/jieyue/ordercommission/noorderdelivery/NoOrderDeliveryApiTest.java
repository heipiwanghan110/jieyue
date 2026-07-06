package com.jieyue.ordercommission.noorderdelivery;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NoOrderDeliveryApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NoOrderDeliveryRepository repository;

    @BeforeEach
    void clearRecords() {
        repository.deleteAll();
    }

    @Test
    void endpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/no-order-deliveries"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanCreateUpdateListAndDeleteRecord() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MvcResult createResult = mockMvc.perform(post("/api/no-order-deliveries")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deliveryDate": "2026-06-29",
                                  "salesGroup": "JY",
                                  "customerId": null,
                                  "customerOrderDept": "MRO采购部",
                                  "customerOrderContact": "王工",
                                  "customerPurchaser": "刘小姐",
                                  "productId": "P-100",
                                  "productName": "测试商品",
                                  "quantity": 3,
                                  "unit": "个",
                                  "salesPrice": 20,
                                  "assignee": "王伟昭",
                                  "status": "无订单",
                                  "costPrice": 10,
                                  "supplierId": null,
                                  "remarks": "独立无订单送货"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.salesGroup").value("JY"))
                .andExpect(jsonPath("$.salesAmount").value(60))
                .andExpect(jsonPath("$.costAmount").value(30))
                .andReturn();

        Integer id = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/no-order-deliveries")
                        .header("Authorization", "Bearer " + token)
                        .param("productId", "P-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].productId").value("P-100"));

        mockMvc.perform(put("/api/no-order-deliveries/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deliveryDate": "2026-06-30",
                                  "salesGroup": "JY",
                                  "productId": "P-100",
                                  "productName": "测试商品-改",
                                  "quantity": 4,
                                  "unit": "个",
                                  "salesPrice": 25,
                                  "status": "有订单",
                                  "costPrice": 12
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("测试商品-改"))
                .andExpect(jsonPath("$.salesAmount").value(100))
                .andExpect(jsonPath("$.costAmount").value(48));

        mockMvc.perform(delete("/api/no-order-deliveries")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ids":[%d]}
                                """.formatted(id)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/no-order-deliveries")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void salesGroupFilterUsesUserManagementSalesGroup() throws Exception {
        String adminToken = loginAndGetToken("admin", "admin123");
        createRecord(adminToken, "JY", "P-JY");
        createRecord(adminToken, "LM", "P-LM");

        String leadToken = loginAndGetToken("sales_lead", "lead123");

        mockMvc.perform(get("/api/no-order-deliveries")
                        .header("Authorization", "Bearer " + leadToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].salesGroup").value("JY"))
                .andExpect(jsonPath("$.content[0].productId").value("P-JY"));

        mockMvc.perform(post("/api/no-order-deliveries")
                        .header("Authorization", "Bearer " + leadToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deliveryDate": "2026-06-29",
                                  "salesGroup": "LM",
                                  "productId": "P-LM-NEW",
                                  "productName": "不能录入其他组",
                                  "quantity": 1
                                }
                                """))
                .andExpect(status().isBadRequest());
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

    private void createRecord(String token, String salesGroup, String productId) throws Exception {
        mockMvc.perform(post("/api/no-order-deliveries")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deliveryDate": "2026-06-29",
                                  "salesGroup": "%s",
                                  "productId": "%s",
                                  "productName": "测试商品",
                                  "quantity": 1
                                }
                                """.formatted(salesGroup, productId)))
                .andExpect(status().isCreated());
    }
}
