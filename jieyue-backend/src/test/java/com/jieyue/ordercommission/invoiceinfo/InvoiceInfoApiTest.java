package com.jieyue.ordercommission.invoiceinfo;

import com.jayway.jsonpath.JsonPath;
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

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InvoiceInfoApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InvoiceInfoRepository repository;

    @BeforeEach
    void clearRecords() {
        repository.deleteAll();
    }

    @Test
    void endpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/invoice-infos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanCreateListUpdateDeleteAndImportInvoiceInfo() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MvcResult createResult = mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-04-17T16:49:21",
                                  "orderNo": "S100-4500204264",
                                  "productId": "142405288",
                                  "productName": "过滤减压阀",
                                  "brand": "SMC",
                                  "model": "AW40-04BG-A",
                                  "quantity": 2,
                                  "unit": "PCS/PCS",
                                  "salesPrice": 257.51,
                                  "salesPriceTaxInclusive": 290.98,
                                  "salesAmount": 515.01,
                                  "salesAmountTaxInclusive": 581.96
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value("过滤减压阀"))
                .andExpect(jsonPath("$.orderNo").value("S100-4500204264"))
                .andExpect(jsonPath("$.recordDate").value(startsWith(LocalDate.now().toString())))
                .andExpect(jsonPath("$.supplier").doesNotExist())
                .andExpect(jsonPath("$.priceBase").doesNotExist())
                .andExpect(jsonPath("$.orderReferenceNo").doesNotExist())
                .andExpect(jsonPath("$.taxRate").value(1.13))
                .andExpect(jsonPath("$.status").value("ORDER_UNLINKED"))
                .andExpect(jsonPath("$.statusLabel").value("未关联订单"))
                .andReturn();

        Integer id = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");
        String createdRecordDate = JsonPath.read(createResult.getResponse().getContentAsString(), "$.recordDate");

        mockMvc.perform(get("/api/invoice-infos")
                        .header("Authorization", "Bearer " + token)
                        .param("orderNo", "S100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(put("/api/invoice-infos/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordDate": "2026-04-17T17:49:21",
                                  "orderNo": "S100-4500204264",
                                  "productId": "142405288",
                                  "productName": "过滤减压阀-更新",
                                  "brand": "SMC",
                                  "model": "AW40-04BG-A",
                                  "quantity": 2,
                                  "unit": "PCS/PCS"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("过滤减压阀-更新"))
                .andExpect(jsonPath("$.recordDate").value(createdRecordDate))
                .andExpect(jsonPath("$.updatedAt").value(startsWith(LocalDate.now().toString())));

        mockMvc.perform(get("/api/invoice-infos/import/template")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "invoice-infos.xlsx",
                InvoiceInfoColumns.IMPORT_HEADERS,
                List.of(List.of(
                        "S100-IMPORT-1",
                        "142405289",
                        "导入商品",
                        "品牌A",
                        "MODEL-A",
                        "1",
                        "PCS",
                        "100",
                        "113",
                        "",
                        "",
                        "2026-05-28"
                ))
        );

        mockMvc.perform(multipart("/api/invoice-infos/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        mockMvc.perform(get("/api/invoice-infos")
                        .header("Authorization", "Bearer " + token)
                .param("orderNo", "S100-IMPORT-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].recordDate").value(startsWith(LocalDate.now().toString())))
                .andExpect(jsonPath("$.content[0].invoiceDate").value("2026-05-28"))
                .andExpect(jsonPath("$.content[0].salesAmount").value(100))
                .andExpect(jsonPath("$.content[0].salesAmountTaxInclusive").value(113))
                .andExpect(jsonPath("$.content[0].taxRate").value(1.13));

        mockMvc.perform(get("/api/invoice-infos/export")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/invoice-infos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[" + id + "]}"))
                .andExpect(status().isOk());
    }

    @Test
    void importAllowsOptionalTrailingFieldsToBeEmpty() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "invoice-infos-empty-optional.xlsx",
                InvoiceInfoColumns.IMPORT_HEADERS,
                List.of(List.of(
                        "S100-OPTIONAL-1",
                        "142405290",
                        "可选字段为空商品",
                        "品牌B",
                        "MODEL-B",
                        "1",
                        "PCS",
                        "100",
                        "113",
                        "100",
                        "113",
                        "2026-05-28"
                ))
        );

        mockMvc.perform(multipart("/api/invoice-infos/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        mockMvc.perform(get("/api/invoice-infos")
                        .header("Authorization", "Bearer " + token)
                .param("orderNo", "S100-OPTIONAL-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].recordDate").value(startsWith(LocalDate.now().toString())))
                .andExpect(jsonPath("$.content[0].invoiceDate").value("2026-05-28"))
                .andExpect(jsonPath("$.content[0].supplier").doesNotExist())
                .andExpect(jsonPath("$.content[0].priceBase").doesNotExist())
                .andExpect(jsonPath("$.content[0].orderReferenceNo").doesNotExist())
                .andExpect(jsonPath("$.content[0].taxRate").value(1.13));
    }

    @Test
    void importRejectsBlankInvoiceDate() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MockMultipartFile file = ExcelTestHelper.createWorkbook(
                "invoice-infos-missing-invoice-date.xlsx",
                InvoiceInfoColumns.IMPORT_HEADERS,
                List.of(List.of(
                        "S100-MISSING-DATE",
                        "142405291",
                        "缺少开票日",
                        "品牌C",
                        "MODEL-C",
                        "1",
                        "PCS",
                        "100",
                        "113",
                        "100",
                        "113",
                        ""
                ))
        );

        mockMvc.perform(multipart("/api/invoice-infos/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(0))
                .andExpect(jsonPath("$.failCount").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("开票日"))
                .andExpect(jsonPath("$.errors[0].message").value("开票日不能为空"));
    }

    @Test
    void canCancelInvoiceInfo() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MvcResult createResult = mockMvc.perform(post("/api/invoice-infos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderNo": "S100-CANCEL-1",
                                  "productId": "142405292",
                                  "productName": "待取消商品",
                                  "quantity": 1,
                                  "invoiceDate": "2026-05-28"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Integer id = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/invoice-infos/" + id + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CUSTOMER_CANCELLED"))
                .andExpect(jsonPath("$.statusLabel").value("客户取消开票"));

        mockMvc.perform(post("/api/invoice-infos/" + id + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CUSTOMER_CANCELLED"));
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
