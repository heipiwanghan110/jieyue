package com.jieyue.ordercommission.salesgroupinfo;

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
class SalesGroupInfoApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SalesGroupInfoRepository salesGroupInfoRepository;

    @BeforeEach
    void clearData() {
        salesGroupInfoRepository.deleteAll();
    }

    @Test
    void endpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/sales-group-infos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("未登录或登录已失效"));
    }

    @Test
    void adminCanCreateSalesGroupInfo() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(post("/api/sales-group-infos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samplePayload("捷粤科技", "王伟昭")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.companyShortName").value("捷粤科技"))
                .andExpect(jsonPath("$.invoiceTitle").value("广州捷粤科技有限公司"))
                .andExpect(jsonPath("$.invoiceTaxNo").value("91440101MA5XXXXXX"))
                .andExpect(jsonPath("$.groupLeader").value("王伟昭"))
                .andExpect(jsonPath("$.groupMembers", hasSize(2)))
                .andExpect(jsonPath("$.groupMembers[0]").value("李敏"))
                .andExpect(jsonPath("$.warehouseContact").value("张仓管 13800001111"));
    }

    @Test
    void canSearchByCompanyShortNameAndGroupLeader() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        createSample(token, "华南一组", "王伟昭");
        createSample(token, "华南二组", "陈浩");

        mockMvc.perform(get("/api/sales-group-infos")
                        .header("Authorization", "Bearer " + token)
                        .param("companyShortName", "华南一"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].companyShortName").value("华南一组"));

        mockMvc.perform(get("/api/sales-group-infos")
                        .header("Authorization", "Bearer " + token)
                        .param("groupLeader", "陈浩"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].companyShortName").value("华南二组"));
    }

    @Test
    void canUpdateSalesGroupInfo() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long id = createSample(token, "华南一组", "王伟昭");

        mockMvc.perform(put("/api/sales-group-infos/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samplePayload("华南一组（更新）", "李敏")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyShortName").value("华南一组（更新）"))
                .andExpect(jsonPath("$.groupLeader").value("李敏"));
    }

    @Test
    void duplicateCompanyShortNameIsRejected() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        createSample(token, "华南一组", "王伟昭");

        mockMvc.perform(post("/api/sales-group-infos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samplePayload("华南一组", "陈浩")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("公司简称已存在"));
    }

    @Test
    void canDeleteSalesGroupInfo() throws Exception {
        String token = loginAndGetToken("admin", "admin123");
        long id = createSample(token, "待删除组", "王伟昭");

        mockMvc.perform(delete("/api/sales-group-infos/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/sales-group-infos/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("销售组信息不存在"));
    }

    private long createSample(String token, String shortName, String leader) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/sales-group-infos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samplePayload(shortName, leader)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(), "$.id").longValue();
    }

    private String samplePayload(String shortName, String leader) {
        return """
                {
                  "companyShortName": "%s",
                  "invoiceTitle": "广州捷粤科技有限公司",
                  "invoiceTaxNo": "91440101MA5XXXXXX",
                  "invoiceAddress": "广州市黄埔区科学城开创大道188号",
                  "invoicePhone": "020-88888888",
                  "invoiceBankName": "中国工商银行广州分行",
                  "invoiceBankAccount": "3602012345678901234",
                  "deliveryRecipient": "张收货",
                  "deliveryPhone": "13900001234",
                  "deliveryAddress": "广州市黄埔区仓库A区1号门",
                  "groupLeader": "%s",
                  "groupMembers": ["李敏", "陈浩"],
                  "warehouseContact": "张仓管 13800001111"
                }
                """.formatted(shortName, leader);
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
