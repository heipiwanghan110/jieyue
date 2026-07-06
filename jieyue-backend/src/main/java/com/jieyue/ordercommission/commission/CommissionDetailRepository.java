package com.jieyue.ordercommission.commission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommissionDetailRepository extends JpaRepository<CommissionDetail, Long> {

    List<CommissionDetail> findBySettlementIdOrderByIdAsc(Long settlementId);

    void deleteBySettlementId(Long settlementId);

    boolean existsBySettlementIdAndStatus(Long settlementId, CommissionDetailStatus status);
}
