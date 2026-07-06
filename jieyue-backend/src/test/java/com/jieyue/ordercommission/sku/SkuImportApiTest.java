package com.jieyue.ordercommission.sku;



import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.BeforeEach;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;

import org.springframework.mock.web.MockMultipartFile;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;



import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;



import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;



@SpringBootTest

@AutoConfigureMockMvc

class SkuImportApiTest {

    private static final String[] SKU_IMPORT_HEADERS = SkuCommissionFields.importTemplateHeaders();

    @Autowired

    private MockMvc mockMvc;



    @Autowired

    private SkuRepository skuRepository;

    @Autowired

    private SkuCommissionRateRepository skuCommissionRateRepository;



    @Autowired

    private com.jieyue.ordercommission.customer.CustomerRepository customerRepository;



    private String token;
    private long customerId;



    @BeforeEach

    void setUp() throws Exception {

        skuCommissionRateRepository.deleteAll();

        skuRepository.deleteAll();

        customerRepository.deleteAll();

        token = login();

        customerId = createCustomer();

    }



    @Test

    void canDownloadSkuImportTemplate() throws Exception {

        MvcResult result = mockMvc.perform(get("/api/skus/import/template")

                .header("Authorization", "Bearer " + token))

                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename*=UTF-8''SKU%E5%AF%BC%E5%85%A5%E6%A0%87%E5%87%86%E6%A8%A1%E6%9D%BF.xlsx"))
                .andReturn();

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
            var sheet = workbook.getSheetAt(0);
            var header = sheet.getRow(0);
            org.assertj.core.api.Assertions.assertThat(header.getPhysicalNumberOfCells()).isEqualTo(SKU_IMPORT_HEADERS.length);
            org.assertj.core.api.Assertions.assertThat(header.getCell(0).getStringCellValue()).isEqualTo("客户料号Code");
            org.assertj.core.api.Assertions.assertThat(header.getCell(7).getStringCellValue()).isEqualTo("提成人员1");
            org.assertj.core.api.Assertions.assertThat(header.getCell(8).getStringCellValue()).isEqualTo("提成比例1");
            org.assertj.core.api.Assertions.assertThat(header.getCell(26).getStringCellValue()).isEqualTo("提成比例10");
            org.assertj.core.api.Assertions.assertThat(sheet.getDataValidations()).hasSize(SkuCommissionFields.MAX_RATES);
            for (int column : SkuCommissionFields.importCommissionRateColumnIndexes()) {
                org.assertj.core.api.Assertions.assertThat(sheet.getColumnStyle(column).getDataFormatString()).isEqualTo("0.0###\\%");
            }
        }

    }



    @Test

    void canImportValidSkuRows() throws Exception {

        MockMultipartFile file = new MockMultipartFile(

                "file",

                "skus.xlsx",

                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",

                buildImportWorkbook(
                        new String[]{"4214474015-10", "10257270", "胶带", "DOUBLE TAPE", "1250;绿", "3M", "卷", "王伟昭", "10%", "方君玉", "2%", "", "", "", "", "", ""}
                )

        );



        mockMvc.perform(multipart("/api/skus/import").file(file)

                        .header("Authorization", "Bearer " + token))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.successCount").value(1))

                .andExpect(jsonPath("$.failCount").value(0));



        mockMvc.perform(get("/api/skus")

                        .header("Authorization", "Bearer " + token)

                        .param("productId", "10257270"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content[0].productName").value("DOUBLE TAPE"))

                .andExpect(jsonPath("$.content[0].salesCount").value(0))

                .andExpect(jsonPath("$.content[0].salesUntaxedTotal").value(nullValue()))

                .andExpect(jsonPath("$.content[0].commissionRates[0].beneficiary").value("王伟昭"))

                .andExpect(jsonPath("$.content[0].commissionRates[0].rate").value(0.1))

                .andExpect(jsonPath("$.content[0].commissionRates[1].beneficiary").value("方君玉"))

                .andExpect(jsonPath("$.content[0].commissionRates[1].rate").value(0.02));

    }

    @Test
    void importRejectsNonPercentCommissionRate() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"PART-RATE", "SKU-RATE", "", "比例测试商品", "", "", "", "王伟昭", "0.02", "", "", "", "", "", "", "", ""}
                )
        );

        mockMvc.perform(multipart("/api/skus/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(0))
                .andExpect(jsonPath("$.failCount").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("提成比例1"))
                .andExpect(jsonPath("$.errors[0].message").value("提成比例1必须填写百分比数字，例如 10%"));
    }

    @Test
    void importRejectsCommissionRateWithMoreThanFourDecimalPlaces() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"PART-RATE-DEC", "SKU-RATE-DEC", "", "比例小数测试商品", "", "", "", "王伟昭", "1.23456%", "", "", "", "", "", "", "", ""}
                )
        );

        mockMvc.perform(multipart("/api/skus/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(0))
                .andExpect(jsonPath("$.failCount").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("提成比例1"))
                .andExpect(jsonPath("$.errors[0].message").value("提成比例1最多只能填写4位小数"));
    }

    @Test
    void importRejectsOversizedModelAsRowError() throws Exception {
        String longModel = "M".repeat(257);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"PART-LONG", "SKU-LONG", "", "超长型号测试", longModel, "", "", "", "", "", "", "", "", "", "", "", ""}
                )
        );

        mockMvc.perform(multipart("/api/skus/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(0))
                .andExpect(jsonPath("$.failCount").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("商品型号"))
                .andExpect(jsonPath("$.errors[0].message").value("商品型号长度不能超过256个字符"));
    }

    @Test
    void importAllowsModelUpTo256Characters() throws Exception {
        String model = "M".repeat(256);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"PART-256", "SKU-256", "", "256位型号", model, "", "", "", "", "", "", "", "", "", "", "", ""}
                )
        );

        mockMvc.perform(multipart("/api/skus/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));
    }

    @Test
    void importAllowsEmptyCommissionRateWhenBeneficiaryPresent() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"PART-EMPTY-RATE", "SKU-EMPTY-RATE", "", "空比例测试", "", "", "", "王伟昭", "", "方君玉", "2%", "", "", "", "", "", ""}
                )
        );

        mockMvc.perform(multipart("/api/skus/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1))
                .andExpect(jsonPath("$.failCount").value(0));

        var sku = skuRepository.findByCustomerPartNoAndProductId("PART-EMPTY-RATE", "SKU-EMPTY-RATE").orElseThrow();
        var rates = skuCommissionRateRepository.findBySkuIdOrderBySortOrderAsc(sku.getId());
        org.assertj.core.api.Assertions.assertThat(rates).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(rates.get(0).getBeneficiary()).isEqualTo("方君玉");
    }

    @Test
    void importUsesCustomerPartNoAndProductIdAsUniqueKey() throws Exception {
        MockMultipartFile firstFile = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"PART-A", "SKU-001", "旧描述", "旧名称", "M1", "B1", "个", "", "", "", "", "", "", "", "", "", ""}
                )
        );
        mockMvc.perform(multipart("/api/skus/import").file(firstFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1));

        MockMultipartFile updateFile = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"PART-A", "SKU-001", "新描述", "新名称", "M2", "B2", "盒", "", "", "", "", "", "", "", "", "", ""}
                )
        );
        mockMvc.perform(multipart("/api/skus/import").file(updateFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(1));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("partNo", "PART-A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.content[0].productName").value("新名称"))
                .andExpect(jsonPath("$.content[0].customerDescription").value("新描述"));
    }

    @Test
    void importAllowsEitherCustomerPartNoOrProductIdToBeBlank() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "skus.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                buildImportWorkbook(
                        new String[]{"", "SKU-ONLY", "按商品ID导入", "商品ID商品", "", "", "", "", "", "", "", "", "", "", "", "", ""},
                        new String[]{"PART-ONLY", "", "按客户料号导入", "客户料号商品", "", "", "", "", "", "", "", "", "", "", "", "", ""}
                )
        );

        mockMvc.perform(multipart("/api/skus/import").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successCount").value(2))
                .andExpect(jsonPath("$.failCount").value(0));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("productId", "SKU-ONLY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.content[0].customerPartNo").value(nullValue()));

        mockMvc.perform(get("/api/skus")
                        .header("Authorization", "Bearer " + token)
                        .param("partNo", "PART-ONLY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.content[0].productId").value(nullValue()));
    }



    @Test

    void importIgnoresCustomerCodeColumn() throws Exception {

        MockMultipartFile file = new MockMultipartFile(

                "file",

                "skus.xlsx",

                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",

                buildWorkbook(new String[][]{

                        {"客户编号", "客户料号Code", "商品ID", "客户描述", "商品名称", "商品型号", "品牌", "单位", "提成人员1", "提成比例1", "提成人员2", "提成比例2", "提成人员3", "提成比例3", "提成人员4", "提成比例4", "提成人员5", "提成比例5"},

                        {"INVALID", "PART-B", "10257271", "", "商品B", "", "", "", "", "", "", "", "", "", "", "", "", ""}

                })

        );



        mockMvc.perform(multipart("/api/skus/import").file(file)

                        .header("Authorization", "Bearer " + token))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.successCount").value(1))

                .andExpect(jsonPath("$.failCount").value(0));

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

        Number id = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();

    }



    private String login() throws Exception {

        var result = mockMvc.perform(post("/api/auth/login")

                        .contentType(MediaType.APPLICATION_JSON)

                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))

                .andExpect(status().isOk())

                .andReturn();

        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.token");

    }



    private byte[] buildImportWorkbook(String[]... dataRows) throws Exception {
        String[][] rows = new String[dataRows.length + 1][];
        rows[0] = SKU_IMPORT_HEADERS;
        System.arraycopy(dataRows, 0, rows, 1, dataRows.length);
        return buildWorkbook(rows);
    }

    private byte[] buildWorkbook(String[][] rows) throws Exception {

        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            var sheet = workbook.createSheet("SKU");

            for (int r = 0; r < rows.length; r++) {

                var row = sheet.createRow(r);

                for (int c = 0; c < rows[r].length; c++) {

                    row.createCell(c).setCellValue(rows[r][c]);

                }

            }

            workbook.write(out);

            return out.toByteArray();

        }

    }

}


