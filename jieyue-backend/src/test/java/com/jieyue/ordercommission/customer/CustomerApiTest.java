package com.jieyue.ordercommission.customer;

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
class CustomerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void clearCustomers() {
        customerRepository.deleteAll();
    }

    @Test
    void customerEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("未登录或登录已失效"));
    }

    @Test
    void adminCanCreateCustomer() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "S000017506",
                                  "customerName": "乐金化学（广州）",
                                  "aliases": ["LG Chem GZ"],
                                  "department": "FSPM MRO",
                                  "orderer": "方君玉",
                                  "procurementContact": "李采购",
                                  "contactAddress": "广州市天河区",
                                  "contactPerson": "张经理",
                                  "status": "ACTIVE",
                                  "remarks": "重点客户"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerCode").value("S000017506"))
                .andExpect(jsonPath("$.customerName").value("乐金化学（广州）"))
                .andExpect(jsonPath("$.aliases", hasSize(1)))
                .andExpect(jsonPath("$.aliases[0]").value("LG Chem GZ"))
                .andExpect(jsonPath("$.department").value("FSPM MRO"))
                .andExpect(jsonPath("$.orderer").value("方君玉"))
                .andExpect(jsonPath("$.procurementContact").value("李采购"))
                .andExpect(jsonPath("$.contactAddress").value("广州市天河区"))
                .andExpect(jsonPath("$.contactPerson").value("张经理"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.statusLabel").value("正常"))
                .andExpect(jsonPath("$.remarks").value("重点客户"));
    }

    @Test
    void canSearchCustomersByNameAndCode() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        createCustomer(token, "CSOT-MRO", "广州华星光电", "ACTIVE");
        createCustomer(token, "S000031362", "LG Display Vietnam", "ACTIVE");

        mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .param("name", "华星"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].customerName").value("广州华星光电"));

        mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .param("code", "S000031362"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].customerCode").value("S000031362"));
    }

    @Test
    void canUpdateCustomer() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long customerId = createCustomer(token, "S000099999", "测试客户", "ACTIVE");

        mockMvc.perform(put("/api/customers/" + customerId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "S000099999",
                                  "customerName": "测试客户（已更新）",
                                  "aliases": ["Test Alias"],
                                  "department": "采购部",
                                  "orderer": "张三",
                                  "procurementContact": "李四",
                                  "contactAddress": "深圳市南山区",
                                  "contactPerson": "李联系人",
                                  "status": "DISABLED",
                                  "remarks": "已停用"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("测试客户（已更新）"))
                .andExpect(jsonPath("$.status").value("DISABLED"))
                .andExpect(jsonPath("$.statusLabel").value("停用"));
    }

    @Test
    void matchEndpointFindsActiveCustomerByAlias() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "ALIAS-MATCH-001",
                                  "customerName": "别名匹配专测客户",
                                  "aliases": ["华星光电", "CSOT"],
                                  "department": "大型LCD M生产Team",
                                  "orderer": "陈荣煊",
                                  "procurementContact": "赵采购",
                                  "contactAddress": "广州市黄埔区",
                                  "contactPerson": "陈经理",
                                  "status": "ACTIVE",
                                  "remarks": ""
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/customers/match")
                        .header("Authorization", "Bearer " + token)
                        .param("keyword", "华星光电"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].customerCode").value("ALIAS-MATCH-001"));
    }

    @Test
    void disabledCustomerIsExcludedFromMatchResults() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long customerId = createCustomer(token, "S000088888", "停用测试客户", "DISABLED");

        mockMvc.perform(get("/api/customers/match")
                        .header("Authorization", "Bearer " + token)
                        .param("keyword", "停用测试客户"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(put("/api/customers/" + customerId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "S000088888",
                                  "customerName": "停用测试客户",
                                  "aliases": [],
                                  "department": "",
                                  "orderer": "",
                                  "procurementContact": "",
                                  "contactAddress": "",
                                  "contactPerson": "",
                                  "status": "DISABLED",
                                  "remarks": ""
                                }
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void duplicateCustomerCodeIsRejected() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        createCustomer(token, "S000077777", "客户A", "ACTIVE");

        mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "S000077777",
                                  "customerName": "客户B",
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
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("客户编号已存在"));
    }

    private long createCustomer(String token, String code, String name, String status) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerCode": "%s",
                                  "customerName": "%s",
                                  "aliases": [],
                                  "department": "",
                                  "orderer": "",
                                  "procurementContact": "",
                                  "contactAddress": "",
                                  "contactPerson": "",
                                  "status": "%s",
                                  "remarks": ""
                                }
                                """.formatted(code, name, status)))
                .andExpect(status().isCreated())
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    @Test
    void adminCanBatchDeleteCustomers() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long customerId = createCustomer(token, "S000099999", "待删除客户", "ACTIVE");

        mockMvc.perform(delete("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[" + customerId + "]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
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
