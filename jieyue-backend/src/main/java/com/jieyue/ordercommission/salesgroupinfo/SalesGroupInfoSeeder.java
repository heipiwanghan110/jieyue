package com.jieyue.ordercommission.salesgroupinfo;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Component
public class SalesGroupInfoSeeder {

    private static final String SEED_RESOURCE = "seed/sales-group-infos.json";

    private final SalesGroupInfoRepository salesGroupInfoRepository;
    private final ObjectMapper objectMapper;

    public SalesGroupInfoSeeder(SalesGroupInfoRepository salesGroupInfoRepository, ObjectMapper objectMapper) {
        this.salesGroupInfoRepository = salesGroupInfoRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void seedFromExcelFile() throws IOException {
        ClassPathResource resource = new ClassPathResource(SEED_RESOURCE);
        if (!resource.exists()) {
            return;
        }

        List<SalesGroupInfoSeedRecord> records;
        try (InputStream inputStream = resource.getInputStream()) {
            records = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
        }

        for (SalesGroupInfoSeedRecord record : records) {
            upsert(record);
        }
    }

    private void upsert(SalesGroupInfoSeedRecord record) {
        String shortName = normalize(record.companyShortName());
        if (shortName.isEmpty()) {
            return;
        }

        String empty = "";
        SalesGroupInfo info = salesGroupInfoRepository.findByCompanyShortName(shortName)
                .orElseGet(() -> new SalesGroupInfo(
                        shortName,
                        empty,
                        empty,
                        empty,
                        empty,
                        empty,
                        empty,
                        empty,
                        empty,
                        empty,
                        empty,
                        List.<String>of(),
                        empty
                ));

        info.update(
                shortName,
                normalize(record.invoiceTitle()),
                normalize(record.invoiceTaxNo()),
                normalize(record.invoiceAddress()),
                normalize(record.invoicePhone()),
                normalize(record.invoiceBankName()),
                normalize(record.invoiceBankAccount()),
                normalize(record.deliveryRecipient()),
                normalize(record.deliveryPhone()),
                normalize(record.deliveryAddress()),
                normalize(record.groupLeader()),
                record.groupMembers() == null ? List.of() : record.groupMembers(),
                normalize(record.warehouseContact())
        );

        salesGroupInfoRepository.save(info);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
