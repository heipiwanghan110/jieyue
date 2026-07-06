package com.jieyue.ordercommission.commission;

import com.jieyue.ordercommission.invoiceinfo.InvoiceInfo;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoRepository;
import com.jieyue.ordercommission.invoiceinfo.InvoiceInfoStatusSupport;
import com.jieyue.ordercommission.order.OrderGroup;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.order.OrderLineStatusSupport;
import com.jieyue.ordercommission.sku.SkuCommissionRate;
import com.jieyue.ordercommission.sku.SkuCommissionRateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import com.jieyue.ordercommission.common.MonthRange;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CommissionService {

    private final OrderLineRepository orderLineRepository;
    private final OrderGroupRepository orderGroupRepository;
    private final InvoiceInfoRepository invoiceInfoRepository;
    private final SkuCommissionRateRepository skuCommissionRateRepository;

    public CommissionService(
            OrderLineRepository orderLineRepository,
            OrderGroupRepository orderGroupRepository,
            InvoiceInfoRepository invoiceInfoRepository,
            SkuCommissionRateRepository skuCommissionRateRepository
    ) {
        this.orderLineRepository = orderLineRepository;
        this.orderGroupRepository = orderGroupRepository;
        this.invoiceInfoRepository = invoiceInfoRepository;
        this.skuCommissionRateRepository = skuCommissionRateRepository;
    }

    @Transactional(readOnly = true)
    public CommissionReportResponse queryReport(String month, String monthFrom, String monthTo) {
        MonthRange range = MonthRange.resolve(month, monthFrom, monthTo);
        LocalDate orderStart = range.periodStart();
        LocalDate orderEnd = range.to().atEndOfMonth();
        Map<String, PersonnelAggregate> aggregates = buildAggregatesByCommissionPersonnel(orderStart, orderEnd);

        BigDecimal totalInvoiced = BigDecimal.ZERO;
        BigDecimal totalCommission = BigDecimal.ZERO;
        List<CommissionReportRowResponse> details = new ArrayList<>();
        for (PersonnelAggregate aggregate : aggregates.values()) {
            totalInvoiced = totalInvoiced.add(aggregate.invoicedAmount());
            totalCommission = totalCommission.add(aggregate.commissionAmount());
            details.add(new CommissionReportRowResponse(
                    aggregate.personnel(),
                    aggregate.salesGroup(),
                    aggregate.orderCount(),
                    aggregate.orderAmount(),
                    aggregate.invoicedAmount(),
                    aggregate.commissionAmount()
            ));
        }

        return new CommissionReportResponse(
                range.label(),
                range.from().toString(),
                range.to().toString(),
                totalInvoiced,
                totalCommission,
                details
        );
    }

    @Transactional(readOnly = true)
    public BigDecimal commissionTotalForRange(MonthRange range) {
        return queryReport(null, range.from().toString(), range.to().toString()).totalCommission();
    }

    @Transactional(readOnly = true)
    public BigDecimal monthlyCommissionTotal(String month) {
        return queryReport(month, null, null).totalCommission();
    }

    private Map<String, PersonnelAggregate> buildAggregatesByCommissionPersonnel(LocalDate start, LocalDate end) {
        Map<Long, String> salesGroupByGroupId = loadSalesGroupByGroupId();
        Map<String, PersonnelAggregate> map = new LinkedHashMap<>();
        for (OrderLine line : orderLineRepository.findByOrderDateBetween(start, end)) {
            if (!OrderLineStatusSupport.isActive(line)) {
                continue;
            }
            if (line.getSkuId() == null) {
                continue;
            }
            List<SkuCommissionRate> rates = skuCommissionRateRepository.findBySkuIdOrderBySortOrderAsc(line.getSkuId());
            if (rates.isEmpty()) {
                continue;
            }

            BigDecimal salesAmount = resolveSalesAmount(line);
            BigDecimal invoicedAmount = resolveInvoicedSalesAmount(line);
            String salesGroup = resolveSalesGroup(line, salesGroupByGroupId);

            for (SkuCommissionRate rateConfig : rates) {
                String personnel = normalize(rateConfig.getBeneficiary());
                if (personnel.isEmpty() || rateConfig.getRate() == null) {
                    continue;
                }
                BigDecimal lineCommission = invoicedAmount
                        .multiply(rateConfig.getRate())
                        .setScale(4, RoundingMode.HALF_UP);
                String aggregateKey = personnel + "\u0001" + salesGroup;
                map.compute(aggregateKey, (key, aggregate) -> {
                    if (aggregate == null) {
                        return new PersonnelAggregate(
                                personnel,
                                salesGroup,
                                1,
                                salesAmount,
                                invoicedAmount,
                                lineCommission
                        );
                    }
                    return aggregate.add(salesAmount, invoicedAmount, lineCommission);
                });
            }
        }
        return map;
    }

    private Map<Long, String> loadSalesGroupByGroupId() {
        Map<Long, String> salesGroupByGroupId = new HashMap<>();
        for (OrderGroup group : orderGroupRepository.findAll()) {
            salesGroupByGroupId.put(group.getId(), normalize(group.getSalesGroup()));
        }
        return salesGroupByGroupId;
    }

    private String resolveSalesGroup(OrderLine line, Map<Long, String> salesGroupByGroupId) {
        String salesGroup = normalize(line.getSalesGroup());
        if (!salesGroup.isEmpty()) {
            return salesGroup;
        }
        if (line.getOrderGroupId() == null) {
            return "";
        }
        return salesGroupByGroupId.getOrDefault(line.getOrderGroupId(), "");
    }

    private BigDecimal resolveInvoicedSalesAmount(OrderLine line) {
        String orderNo = normalize(line.getPoNo1()) + normalize(line.getPoNo2());
        if (orderNo.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal fromInvoiceInfos = invoiceInfoRepository.findByOrderNo(orderNo).stream()
                .filter(InvoiceInfoStatusSupport::isActive)
                .map(InvoiceInfo::getSalesAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (fromInvoiceInfos.compareTo(BigDecimal.ZERO) > 0) {
            return fromInvoiceInfos;
        }
        String dashedOrderNo = buildDashedOrderNo(line.getPoNo1(), line.getPoNo2());
        if (!dashedOrderNo.isEmpty()) {
            fromInvoiceInfos = invoiceInfoRepository.findByOrderNo(dashedOrderNo).stream()
                    .filter(InvoiceInfoStatusSupport::isActive)
                    .map(InvoiceInfo::getSalesAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (fromInvoiceInfos.compareTo(BigDecimal.ZERO) > 0) {
                return fromInvoiceInfos;
            }
        }
        return line.getInvoiceAmount() != null ? line.getInvoiceAmount() : BigDecimal.ZERO;
    }

    private String buildDashedOrderNo(String poNo1, String poNo2) {
        String po1 = normalize(poNo1);
        String po2 = normalize(poNo2);
        if (po1.isEmpty() && po2.isEmpty()) {
            return "";
        }
        if (po2.isEmpty()) {
            return po1;
        }
        return po1 + "-" + po2;
    }

    private BigDecimal resolveSalesAmount(OrderLine line) {
        if (line.getSalesAmount() != null) {
            return line.getSalesAmount();
        }
        if (line.getSalesPrice() != null && line.getQuantity() != null) {
            return line.getSalesPrice().multiply(line.getQuantity());
        }
        return BigDecimal.ZERO;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private record PersonnelAggregate(
            String personnel,
            String salesGroup,
            int orderCount,
            BigDecimal orderAmount,
            BigDecimal invoicedAmount,
            BigDecimal commissionAmount
    ) {
        PersonnelAggregate add(BigDecimal salesAmount, BigDecimal invoiced, BigDecimal lineCommission) {
            return new PersonnelAggregate(
                    personnel,
                    salesGroup,
                    orderCount + 1,
                    orderAmount.add(salesAmount),
                    invoicedAmount.add(invoiced),
                    commissionAmount.add(lineCommission)
            );
        }
    }
}
