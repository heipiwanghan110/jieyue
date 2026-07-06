package com.jieyue.ordercommission.commission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommissionSettlementRepository extends JpaRepository<CommissionSettlement, Long> {

    List<CommissionSettlement> findAllByOrderByCreatedAtDesc();

    Optional<CommissionSettlement> findBySettlementMonth(String settlementMonth);
}
