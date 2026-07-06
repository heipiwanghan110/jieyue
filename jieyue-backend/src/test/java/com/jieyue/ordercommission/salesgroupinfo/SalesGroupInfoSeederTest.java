package com.jieyue.ordercommission.salesgroupinfo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SalesGroupInfoSeederTest {

    @Autowired
    private SalesGroupInfoSeeder salesGroupInfoSeeder;

    @Autowired
    private SalesGroupInfoRepository salesGroupInfoRepository;

    @BeforeEach
    void clearData() {
        salesGroupInfoRepository.deleteAll();
    }

    @Test
    void seedsAllExcelSalesGroupInfos() throws Exception {
        salesGroupInfoSeeder.seedFromExcelFile();

        List<SalesGroupInfo> records = salesGroupInfoRepository.findAll();
        assertThat(records).hasSize(8);

        SalesGroupInfo jy = salesGroupInfoRepository.findByCompanyShortName("JY").orElseThrow();
        assertThat(jy.getInvoiceTitle()).isEqualTo("广州捷粤科技有限公司");
        assertThat(jy.getDeliveryRecipient()).isEqualTo("钟智超");
        assertThat(jy.getGroupMemberList()).contains("王伟昭", "谭子斌");
        assertThat(jy.getWarehouseContact()).isEqualTo("钟智超");

        SalesGroupInfo lm = salesGroupInfoRepository.findByCompanyShortName("LM").orElseThrow();
        assertThat(lm.getInvoiceTitle()).isEqualTo("广州立盟科技有限公司");
        assertThat(lm.getDeliveryRecipient()).isEqualTo("钟少华");

        assertThat(salesGroupInfoRepository.findByCompanyShortName("NJ")).isPresent();
    }

    @Test
    void reseedUpdatesExistingRecordByCompanyShortName() throws Exception {
        salesGroupInfoRepository.save(new SalesGroupInfo(
                "JY",
                "旧抬头",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                List.of(),
                ""
        ));

        salesGroupInfoSeeder.seedFromExcelFile();

        SalesGroupInfo jy = salesGroupInfoRepository.findByCompanyShortName("JY").orElseThrow();
        assertThat(jy.getInvoiceTitle()).isEqualTo("广州捷粤科技有限公司");
        assertThat(salesGroupInfoRepository.count()).isEqualTo(8);
    }
}
