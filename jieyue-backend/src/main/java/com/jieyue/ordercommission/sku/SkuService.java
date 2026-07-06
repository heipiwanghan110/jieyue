package com.jieyue.ordercommission.sku;

import com.jieyue.ordercommission.auth.CurrentUserService;
import com.jieyue.ordercommission.common.PageRequestSupport;
import com.jieyue.ordercommission.common.PagedResponse;
import com.jieyue.ordercommission.order.OperationLogService;
import com.jieyue.ordercommission.order.OperationLogSupport;
import com.jieyue.ordercommission.order.OrderLineRepository;
import com.jieyue.ordercommission.user.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SkuService {

    private final SkuRepository skuRepository;
    private final SkuCommissionRateRepository skuCommissionRateRepository;
    private final OrderLineRepository orderLineRepository;
    private final OperationLogService operationLogService;
    private final CurrentUserService currentUserService;

    public SkuService(
            SkuRepository skuRepository,
            SkuCommissionRateRepository skuCommissionRateRepository,
            OrderLineRepository orderLineRepository,
            OperationLogService operationLogService,
            CurrentUserService currentUserService
    ) {
        this.skuRepository = skuRepository;
        this.skuCommissionRateRepository = skuCommissionRateRepository;
        this.orderLineRepository = orderLineRepository;
        this.operationLogService = operationLogService;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SkuResponse> list(
            String productId,
            String partNo,
            String productName,
            String model,
            String brand,
            int page,
            int size
    ) {
        Page<Sku> result = skuRepository.search(
                productId,
                partNo,
                productName,
                model,
                brand,
                PageRequestSupport.of(page, size)
        );
        Map<String, SkuSalesStats> salesStatsByKey = loadSalesStatsByKey();
        return PagedResponse.from(result.map(sku -> toResponse(sku, salesStatsByKey)));
    }

    @Transactional(readOnly = true)
    public SkuMatchResponse match(SkuMatchRequest request) {
        String productId = normalize(request.productId());
        String partNo = normalize(request.customerPartNo());

        if (!productId.isEmpty() && !partNo.isEmpty()) {
            return skuRepository.findByCustomerPartNoAndProductId(partNo, productId)
                    .map(this::toMatchResult)
                    .orElseGet(() -> SkuMatchResponse.failure("未找到商品ID和客户料号匹配的SKU"));
        }

        if (!productId.isEmpty()) {
            return skuRepository.findFirstByProductId(productId)
                    .map(this::toMatchResult)
                    .orElseGet(() -> SkuMatchResponse.failure("未找到商品ID匹配的SKU"));
        }

        if (!partNo.isEmpty()) {
            return skuRepository.findFirstByCustomerPartNo(partNo)
                    .map(this::toMatchResult)
                    .orElseGet(() -> SkuMatchResponse.failure("未找到客户料号匹配的SKU"));
        }

        return SkuMatchResponse.failure("商品ID和客户料号不能同时为空");
    }

    @Transactional
    public SkuResponse create(SkuRequest request) {
        validateProductName(request.productName());
        validateCommissionRates(request);
        String productId = normalize(request.productId());
        String customerPartNo = normalize(request.customerPartNo());
        if (findExistingSku(customerPartNo, productId).isPresent()) {
            throw new DuplicateSkuException();
        }

        Sku sku = new Sku(
                emptyToNull(customerPartNo),
                emptyToNull(productId),
                normalize(request.customerDescription()),
                request.productName().trim(),
                normalize(request.model()),
                normalize(request.brand()),
                normalize(request.unit()),
                deriveCommissionPersonnel(request.commissionRates()),
                0,
                null,
                SkuStatus.ACTIVE
        );
        sku = skuRepository.save(sku);
        saveCommissionRates(sku.getId(), request);
        UserAccount user = currentUserService.requireCurrentUser();
        operationLogService.logCreate(
                user,
                OperationLogSupport.ENTITY_SKU,
                sku.getId(),
                buildSkuSummary(sku)
        );
        return toResponse(sku);
    }

    @Transactional
    public SkuResponse update(Long id, SkuRequest request) {
        Sku sku = skuRepository.findById(id).orElseThrow(SkuNotFoundException::new);
        validateProductName(request.productName());
        validateCommissionRates(request);
        String productId = normalize(request.productId());
        String customerPartNo = normalize(request.customerPartNo());
        if (findExistingSku(customerPartNo, productId)
                .filter(existing -> !existing.getId().equals(id))
                .isPresent()) {
            throw new DuplicateSkuException();
        }

        UserAccount user = currentUserService.requireCurrentUser();
        logIfChanged(user, sku.getId(), "productName", sku.getProductName(), request.productName().trim());

        sku.update(
                emptyToNull(customerPartNo),
                emptyToNull(productId),
                normalize(request.customerDescription()),
                request.productName().trim(),
                normalize(request.model()),
                normalize(request.brand()),
                normalize(request.unit()),
                deriveCommissionPersonnel(request.commissionRates()),
                sku.getSalesCount(),
                sku.getSalesUntaxedTotal()
        );
        skuRepository.save(sku);
        saveCommissionRates(sku.getId(), request);
        return toResponse(sku);
    }

    @Transactional
    public void deleteSkus(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        UserAccount user = currentUserService.requireCurrentUser();
        for (Long id : new LinkedHashSet<>(ids)) {
            if (id == null) {
                continue;
            }
            Sku sku = skuRepository.findById(id).orElse(null);
            if (sku == null) {
                continue;
            }
            operationLogService.logChange(
                    user,
                    OperationLogSupport.ENTITY_SKU,
                    sku.getId(),
                    OperationLogSupport.ACTION_DELETE,
                    buildSkuSummary(sku),
                    null
            );
            skuCommissionRateRepository.deleteBySkuId(sku.getId());
            skuRepository.delete(sku);
        }
    }

    private SkuMatchResponse toMatchResult(Sku sku) {
        if (sku.getStatus() == SkuStatus.DISABLED) {
            return SkuMatchResponse.failure("SKU已停用，不能用于匹配");
        }
        return SkuMatchResponse.success(toResponse(sku));
    }

    private void validateProductName(String productName) {
        if (productName == null || productName.isBlank()) {
            throw new IllegalArgumentException("商品名称不能为空");
        }
    }

    private void validateCommissionRates(SkuRequest request) {
        if (request.commissionRates() == null) {
            return;
        }
        if (request.commissionRates().size() > SkuCommissionFields.MAX_RATES) {
            throw new IllegalArgumentException("提成人员最多支持" + SkuCommissionFields.MAX_RATES + "条");
        }
        for (SkuCommissionRateResponse rate : request.commissionRates()) {
            if (rate.rate() != null) {
                SkuCommissionFields.validate(rate.rate());
            }
        }
    }

    private void saveCommissionRates(Long skuId, SkuRequest request) {
        skuCommissionRateRepository.deleteBySkuId(skuId);
        if (request.commissionRates() == null) {
            return;
        }
        int sortOrder = 1;
        for (SkuCommissionRateResponse rate : request.commissionRates()) {
            if (rate.rate() == null) {
                continue;
            }
            String beneficiary = normalize(rate.beneficiary());
            if (beneficiary.isEmpty()) {
                continue;
            }
            skuCommissionRateRepository.save(new SkuCommissionRate(
                    skuId,
                    beneficiary,
                    rate.rate(),
                    sortOrder++
            ));
        }
    }

    private String deriveCommissionPersonnel(List<SkuCommissionRateResponse> commissionRates) {
        if (commissionRates == null || commissionRates.isEmpty()) {
            return "";
        }
        return commissionRates.stream()
                .filter(rate -> rate.rate() != null)
                .map(rate -> normalize(rate.beneficiary()))
                .filter(name -> !name.isEmpty())
                .collect(Collectors.joining("；"));
    }

    private SkuResponse toResponse(Sku sku) {
        return toResponse(sku, loadSalesStatsByKey());
    }

    private SkuResponse toResponse(Sku sku, Map<String, SkuSalesStats> salesStatsByKey) {
        List<SkuCommissionRate> commissionRates = skuCommissionRateRepository
                .findBySkuIdOrderBySortOrderAsc(sku.getId());
        SkuSalesStats salesStats = lookupSalesStats(sku, salesStatsByKey);
        return SkuResponse.from(sku, commissionRates, salesStats.salesCount(), salesStats.salesUntaxedTotal());
    }

    private Map<String, SkuSalesStats> loadSalesStatsByKey() {
        Map<String, SkuSalesStats> statsByKey = new HashMap<>();
        for (SkuOrderSalesAggregate aggregate : orderLineRepository.aggregateSalesByPartNoAndProductId()) {
            statsByKey.put(
                    salesStatsKey(
                            normalize(aggregate.getCustomerPartNo()),
                            normalize(aggregate.getProductId())
                    ),
                    toSalesStats(aggregate.getSalesCount(), aggregate.getSalesUntaxedTotal())
            );
        }
        return statsByKey;
    }

    private SkuSalesStats lookupSalesStats(Sku sku, Map<String, SkuSalesStats> salesStatsByKey) {
        String customerPartNo = normalize(sku.getCustomerPartNo());
        String productId = normalize(sku.getProductId());
        if (customerPartNo.isEmpty() && productId.isEmpty()) {
            return SkuSalesStats.empty();
        }
        return salesStatsByKey.getOrDefault(salesStatsKey(customerPartNo, productId), SkuSalesStats.empty());
    }

    private SkuSalesStats toSalesStats(Long salesCount, BigDecimal salesUntaxedTotal) {
        int count = salesCount == null ? 0 : salesCount.intValue();
        if (count <= 0) {
            return SkuSalesStats.empty();
        }
        return new SkuSalesStats(count, salesUntaxedTotal);
    }

    private String salesStatsKey(String customerPartNo, String productId) {
        return customerPartNo + "\u0001" + productId;
    }

    private Optional<Sku> findExistingSku(String customerPartNo, String productId) {
        boolean hasPartNo = customerPartNo != null && !customerPartNo.isBlank();
        boolean hasProductId = productId != null && !productId.isBlank();
        if (hasPartNo && hasProductId) {
            return skuRepository.findByCustomerPartNoAndProductId(customerPartNo, productId);
        }
        if (hasPartNo) {
            return skuRepository.findFirstByCustomerPartNo(customerPartNo);
        }
        if (hasProductId) {
            return skuRepository.findFirstByProductId(productId);
        }
        return Optional.empty();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private void logIfChanged(UserAccount user, Long id, String field, String oldValue, String newValue) {
        operationLogService.logChange(user, OperationLogSupport.ENTITY_SKU, id, field, oldValue, newValue);
    }

    private String buildSkuSummary(Sku sku) {
        String productId = sku.getProductId() != null ? sku.getProductId() : "-";
        return sku.getProductName() + " / " + productId;
    }
}
