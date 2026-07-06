package com.jieyue.ordercommission.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface OrderGroupRepository extends JpaRepository<OrderGroup, Long> {

    Optional<OrderGroup> findByCustomerIdAndOrderDateAndAssigneeAndSalesGroup(
            Long customerId,
            LocalDate orderDate,
            String assignee,
            String salesGroup
    );

    boolean existsByCustomerId(Long customerId);
}
