package com.jieyue.ordercommission.dashboard;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalesGroupDashboardExpenseRepository extends JpaRepository<SalesGroupDashboardExpense, Long> {

    Optional<SalesGroupDashboardExpense> findBySalesGroupAndMonth(String salesGroup, String month);

    List<SalesGroupDashboardExpense> findByMonth(String month);

    List<SalesGroupDashboardExpense> findByMonthGreaterThanEqualAndMonthLessThanEqual(String monthFrom, String monthTo);
}
