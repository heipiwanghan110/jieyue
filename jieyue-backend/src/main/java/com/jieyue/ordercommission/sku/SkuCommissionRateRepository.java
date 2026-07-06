package com.jieyue.ordercommission.sku;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkuCommissionRateRepository extends JpaRepository<SkuCommissionRate, Long> {

    List<SkuCommissionRate> findBySkuIdOrderBySortOrderAsc(Long skuId);

    void deleteBySkuId(Long skuId);
}
