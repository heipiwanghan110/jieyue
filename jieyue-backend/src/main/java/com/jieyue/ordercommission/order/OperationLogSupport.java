package com.jieyue.ordercommission.order;

import com.jieyue.ordercommission.customer.CustomerStatus;
import com.jieyue.ordercommission.supplier.SupplierStatus;
import com.jieyue.ordercommission.user.UserRole;

import java.util.List;
import java.util.Map;

public final class OperationLogSupport {

    public static final String ENTITY_ORDER_LINE = "ORDER_LINE";
    public static final String ENTITY_IMPORT_BATCH = "IMPORT_BATCH";
    public static final String ENTITY_CUSTOMER = "CUSTOMER";
    public static final String ENTITY_SUPPLIER = "SUPPLIER";
    public static final String ENTITY_SKU = "SKU";
    public static final String ENTITY_USER = "USER";
    public static final String ENTITY_SALES_GROUP_INFO = "SALES_GROUP_INFO";
    public static final String ENTITY_COMMISSION_SETTLEMENT = "COMMISSION_SETTLEMENT";
    public static final String ENTITY_COMMISSION_DETAIL = "COMMISSION_DETAIL";

    public static final String ACTION_CREATE = "CREATE";
    public static final String ACTION_UPDATE = "UPDATE";
    public static final String ACTION_IMPORT = "IMPORT";
    public static final String ACTION_DELETE = "DELETE";
    public static final String ACTION_STATUS = "STATUS";
    public static final String ACTION_CALCULATE = "CALCULATE";

    private static final Map<String, String> ENTITY_LABELS = Map.ofEntries(
            Map.entry(ENTITY_ORDER_LINE, "订单行台账"),
            Map.entry(ENTITY_IMPORT_BATCH, "导入批次"),
            Map.entry(ENTITY_CUSTOMER, "客户基础资料"),
            Map.entry(ENTITY_SUPPLIER, "供应商资料"),
            Map.entry(ENTITY_SKU, "SKU资料"),
            Map.entry(ENTITY_USER, "用户管理"),
            Map.entry(ENTITY_SALES_GROUP_INFO, "销售组信息"),
            Map.entry(ENTITY_COMMISSION_SETTLEMENT, "提成结算"),
            Map.entry(ENTITY_COMMISSION_DETAIL, "提成明细")
    );

    private static final List<OperationLogFilterOption> MODULE_FILTER_OPTIONS = List.of(
            new OperationLogFilterOption(ENTITY_ORDER_LINE, "订单行台账"),
            new OperationLogFilterOption(ENTITY_IMPORT_BATCH, "导入批次"),
            new OperationLogFilterOption(ENTITY_CUSTOMER, "客户基础资料"),
            new OperationLogFilterOption(ENTITY_SUPPLIER, "供应商资料"),
            new OperationLogFilterOption(ENTITY_SKU, "SKU资料"),
            new OperationLogFilterOption(ENTITY_SALES_GROUP_INFO, "销售组信息"),
            new OperationLogFilterOption(ENTITY_USER, "用户管理")
    );

    private static final List<OperationLogFilterOption> ACTION_FILTER_OPTIONS = List.of(
            new OperationLogFilterOption(ACTION_CREATE, "新增"),
            new OperationLogFilterOption(ACTION_UPDATE, "编辑"),
            new OperationLogFilterOption(ACTION_IMPORT, "导入"),
            new OperationLogFilterOption(ACTION_DELETE, "删除"),
            new OperationLogFilterOption(ACTION_STATUS, "状态变更"),
            new OperationLogFilterOption(ACTION_CALCULATE, "计算")
    );

    private static final Map<String, String> ACTION_LABELS = Map.ofEntries(
            Map.entry(ACTION_CREATE, "新增"),
            Map.entry(ACTION_UPDATE, "编辑"),
            Map.entry(ACTION_IMPORT, "导入"),
            Map.entry(ACTION_DELETE, "删除"),
            Map.entry(ACTION_STATUS, "状态变更"),
            Map.entry(ACTION_CALCULATE, "计算"),
            Map.entry("source", "来源"),
            Map.entry("assignee", "担当"),
            Map.entry("supplierId", "供应商"),
            Map.entry("costPrice", "成本价"),
            Map.entry("remarks", "备注"),
            Map.entry("status", "状态"),
            Map.entry("attachment", "附件"),
            Map.entry("invoice", "开票"),
            Map.entry("enabled", "启用状态"),
            Map.entry("customerCode", "客户编号"),
            Map.entry("customerName", "客户名称"),
            Map.entry("supplierName", "供应商名称"),
            Map.entry("companyShortName", "公司简称"),
            Map.entry("groupLeader", "销售组负责人"),
            Map.entry("displayName", "姓名"),
            Map.entry("role", "角色"),
            Map.entry("productName", "商品名称"),
            Map.entry("password", "密码"),
            Map.entry("commissionRate", "折扣比例"),
            Map.entry("settled", "结算状态"),
            Map.entry("deleted", "删除"),
            Map.entry("unit", "单位"),
            Map.entry("groupMembers", "销售组成员"),
            Map.entry("customerPartNo", "客户料号"),
            Map.entry("productId", "商品ID"),
            Map.entry("commissionPersonnel", "提成人员"),
            Map.entry("assigneeName", "担当姓名"),
            Map.entry("salesGroup", "销售组"),
            Map.entry("username", "用户名")
    );

    private static final Map<String, String> COMMON_VALUE_LABELS = Map.ofEntries(
            Map.entry("true", "是"),
            Map.entry("false", "否"),
            Map.entry("manual", "手工录入"),
            Map.entry("import", "导入"),
            Map.entry("ORDERED", "已订货"),
            Map.entry("ARRIVED", "已到货"),
            Map.entry("SHIPPED", "已发货"),
            Map.entry("CUSTOMER_CANCELLED", "客户取消"),
            Map.entry("ACTIVE", "正常"),
            Map.entry("DISABLED", "停用"),
            Map.entry("ADMIN", "管理员"),
            Map.entry("SALES", "销售员"),
            Map.entry("SALES_LEAD", "销售组长"),
            Map.entry("WAREHOUSE", "仓库"),
            Map.entry("CREATE", "新增"),
            Map.entry("UPDATE", "编辑"),
            Map.entry("IMPORT", "导入"),
            Map.entry("DELETE", "删除"),
            Map.entry("STATUS", "状态变更"),
            Map.entry("CALCULATE", "计算"),
            Map.entry("UNSETTLED", "未结算"),
            Map.entry("SETTLED", "已结算")
    );

    private OperationLogSupport() {
    }

    public static String entityTypeLabel(String entityType) {
        return ENTITY_LABELS.getOrDefault(entityType, entityType);
    }

    public static String actionLabel(String fieldName) {
        if (fieldName == null || fieldName.isBlank()) {
            return "操作";
        }
        return ACTION_LABELS.getOrDefault(fieldName, fieldName);
    }

    public static String formatValue(String fieldName, String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        String trimmed = value.trim();
        if ("deleted".equals(fieldName)) {
            if ("true".equalsIgnoreCase(trimmed)) {
                return "已删除";
            }
            if ("false".equalsIgnoreCase(trimmed)) {
                return "未删除";
            }
        }
        if ("status".equals(fieldName)) {
            String statusLabel = enumLabel(OrderLineStatus.class, trimmed);
            if (statusLabel != null) {
                return statusLabel;
            }
            statusLabel = enumLabel(CustomerStatus.class, trimmed);
            if (statusLabel != null) {
                return statusLabel;
            }
            statusLabel = enumLabel(SupplierStatus.class, trimmed);
            if (statusLabel != null) {
                return statusLabel;
            }
        }
        if ("role".equals(fieldName)) {
            String roleLabel = enumLabel(UserRole.class, trimmed);
            if (roleLabel != null) {
                return roleLabel;
            }
        }
        return COMMON_VALUE_LABELS.getOrDefault(trimmed, trimmed);
    }

    private static <E extends Enum<E>> String enumLabel(Class<E> enumType, String rawValue) {
        try {
            return enumType.getMethod("getLabel").invoke(Enum.valueOf(enumType, rawValue)).toString();
        } catch (ReflectiveOperationException | IllegalArgumentException ex) {
            return null;
        }
    }

    public static OperationLogFilterOptions filterOptions() {
        return new OperationLogFilterOptions(MODULE_FILTER_OPTIONS, ACTION_FILTER_OPTIONS);
    }
}
