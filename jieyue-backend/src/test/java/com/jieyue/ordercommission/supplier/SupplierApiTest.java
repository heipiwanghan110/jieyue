package com.jieyue.ordercommission.supplier;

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
class SupplierApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SupplierRepository supplierRepository;

    @BeforeEach
    void clearSuppliers() {
        supplierRepository.deleteAll();
    }

    @Test
    void supplierEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/suppliers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("未登录或登录已失效"));
    }

    @Test
    void adminCanCreateSupplier() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(post("/api/suppliers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierName": "广州唯奇电源",
                                  "contactPerson": "李工",
                                  "contactInfo": "13800002198",
                                  "mainCategory": "电源适配器",
                                  "status": "ACTIVE",
                                  "remarks": "常用供应商"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.supplierName").value("广州唯奇电源"))
                .andExpect(jsonPath("$.contactPerson").value("李工"))
                .andExpect(jsonPath("$.contactInfo").value("13800002198"))
                .andExpect(jsonPath("$.mainCategory").value("电源适配器"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.statusLabel").value("正常"))
                .andExpect(jsonPath("$.remarks").value("常用供应商"));
    }

    @Test
    void canSearchSuppliersByNameAndContactPerson() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        createSupplier(token, "祺希贸易", "周小姐", "ACTIVE");
        createSupplier(token, "深圳酷博科", "王经理", "PENDING");

        mockMvc.perform(get("/api/suppliers")
                        .header("Authorization", "Bearer " + token)
                        .param("name", "祺希"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].supplierName").value("祺希贸易"));

        mockMvc.perform(get("/api/suppliers")
                        .header("Authorization", "Bearer " + token)
                        .param("contact", "王经理"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].supplierName").value("深圳酷博科"));
    }

    @Test
    void canUpdateSupplier() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long supplierId = createSupplier(token, "测试供应商", "张三", "ACTIVE");

        mockMvc.perform(put("/api/suppliers/" + supplierId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierName": "测试供应商（已更新）",
                                  "contactPerson": "李四",
                                  "contactInfo": "020-88888888",
                                  "mainCategory": "气动元件",
                                  "status": "DISABLED",
                                  "remarks": "已停用"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supplierName").value("测试供应商（已更新）"))
                .andExpect(jsonPath("$.contactPerson").value("李四"))
                .andExpect(jsonPath("$.status").value("DISABLED"))
                .andExpect(jsonPath("$.statusLabel").value("停用"));
    }

    @Test
    void supplierCanBeFetchedByIdForReference() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long supplierId = createSupplier(token, "引用测试供应商", "赵工", "ACTIVE");

        mockMvc.perform(get("/api/suppliers/" + supplierId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) supplierId))
                .andExpect(jsonPath("$.supplierName").value("引用测试供应商"));
    }

    @Test
    void selectableEndpointReturnsOnlyActiveSuppliers() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        createSupplier(token, "正常供应商", "联系人A", "ACTIVE");
        createSupplier(token, "待确认供应商", "联系人B", "PENDING");
        createSupplier(token, "停用供应商", "联系人C", "DISABLED");

        mockMvc.perform(get("/api/suppliers/selectable")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].supplierName").value("正常供应商"));
    }

    @Test
    void disabledSupplierIsExcludedFromMatchResults() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        createSupplier(token, "停用匹配供应商", "王经理", "DISABLED");

        mockMvc.perform(get("/api/suppliers/match")
                        .header("Authorization", "Bearer " + token)
                        .param("keyword", "停用匹配供应商"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private long createSupplier(String token, String name, String contact, String status) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/suppliers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierName": "%s",
                                  "contactPerson": "%s",
                                  "contactInfo": "",
                                  "mainCategory": "",
                                  "status": "%s",
                                  "remarks": ""
                                }
                                """.formatted(name, contact, status)))
                .andExpect(status().isCreated())
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    @Test
    void adminCanBatchDeleteSuppliers() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long supplierId = createSupplier(token, "待删除供应商", "联系人", "ACTIVE");

        mockMvc.perform(delete("/api/suppliers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[" + supplierId + "]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/suppliers")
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
