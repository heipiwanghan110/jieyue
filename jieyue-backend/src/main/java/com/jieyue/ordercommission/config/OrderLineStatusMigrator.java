package com.jieyue.ordercommission.config;

import com.jieyue.ordercommission.order.OrderGroup;
import com.jieyue.ordercommission.order.OrderGroupRepository;
import com.jieyue.ordercommission.order.OrderGroupSummaryHelper;
import com.jieyue.ordercommission.order.OrderLine;
import com.jieyue.ordercommission.order.OrderLineRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 状态迁移后刷新订单组汇总，使 group.status 与行状态一致。
 */
@Component
@Profile("docker")
@Order(0)
public class OrderLineStatusMigrator implements ApplicationRunner {

    private final OrderGroupRepository orderGroupRepository;
    private final OrderLineRepository orderLineRepository;

    public OrderLineStatusMigrator(
            OrderGroupRepository orderGroupRepository,
            OrderLineRepository orderLineRepository
    ) {
        this.orderGroupRepository = orderGroupRepository;
        this.orderLineRepository = orderLineRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        refreshOrderGroupSummaries();
    }

    private void refreshOrderGroupSummaries() {
        for (OrderGroup group : orderGroupRepository.findAll()) {
            List<OrderLine> lines = orderLineRepository.findByOrderGroupId(group.getId());
            group.updateSummary(
                    lines.size(),
                    OrderGroupSummaryHelper.totalSalesAmount(lines),
                    OrderGroupSummaryHelper.summarize(lines)
            );
        }
    }
}
