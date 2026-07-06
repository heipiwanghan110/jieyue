package com.jieyue.ordercommission.auth;

import com.jieyue.ordercommission.user.UserRole;

import java.util.List;

public record MenuItem(String key, String label, List<MenuItem> children) {

    public MenuItem {
        children = children == null ? List.of() : List.copyOf(children);
    }

    public MenuItem(String key, String label) {
        this(key, label, List.of());
    }

    public static MenuItem dashboard() {
        return new MenuItem("dashboard", "首页");
    }

    public static MenuItem orderInfo(List<MenuItem> children) {
        return new MenuItem("orders", "订单信息", children);
    }

    public static MenuItem masterData(List<MenuItem> children) {
        return new MenuItem("master-data", "基础资料", children);
    }

    public static MenuItem orderLines() {
        return new MenuItem("order-lines", "订单行台账");
    }

    public static MenuItem noOrderDeliveries() {
        return new MenuItem("no-order-deliveries", "无订单送货记录");
    }

    public static MenuItem invoiceInfos() {
        return new MenuItem("invoice-infos", "开票信息");
    }

    public static MenuItem sku() {
        return new MenuItem("sku", "SKU资料");
    }

    public static MenuItem suppliers() {
        return new MenuItem("suppliers", "供应商资料");
    }

    public static MenuItem customers() {
        return new MenuItem("customers", "客户基础资料");
    }

    public static MenuItem salesGroupInfos() {
        return new MenuItem("sales-group-infos", "销售组信息");
    }

    public static MenuItem salesGroupPeople() {
        return new MenuItem("sales-group-people", "销售组人员信息");
    }

    public static MenuItem operationLogs() {
        return new MenuItem("operation-logs", "操作日志");
    }

    public static MenuItem users() {
        return new MenuItem("users", "用户管理");
    }

    public static List<MenuItem> forRole(UserRole role) {
        return switch (role) {
            case ADMIN -> List.of(
                    dashboard(),
                    orderInfo(List.of(orderLines(), noOrderDeliveries(), invoiceInfos())),
                    masterData(List.of(sku(), suppliers(), customers(), salesGroupInfos(), salesGroupPeople())),
                    operationLogs(),
                    users()
            );
            case SALES, SALES_LEAD -> List.of(
                    dashboard(),
                    orderInfo(List.of(orderLines(), noOrderDeliveries(), invoiceInfos())),
                    masterData(List.of(sku(), customers(), salesGroupInfos(), salesGroupPeople()))
            );
            case WAREHOUSE -> List.of(
                    dashboard(),
                    orderInfo(List.of(orderLines()))
            );
        };
    }
}
