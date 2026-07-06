package com.jieyue.ordercommission.commission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CommissionRuleRepository extends JpaRepository<CommissionRule, Long> {

    List<CommissionRule> findAllByOrderByVersionDesc();

    Optional<CommissionRule> findFirstByEffectiveFromLessThanEqualAndEffectiveToIsNullOrderByVersionDesc(LocalDate date);

    Optional<CommissionRule> findFirstByEffectiveFromLessThanEqualAndEffectiveToGreaterThanEqualOrderByVersionDesc(
            LocalDate from,
            LocalDate to
    );
}
