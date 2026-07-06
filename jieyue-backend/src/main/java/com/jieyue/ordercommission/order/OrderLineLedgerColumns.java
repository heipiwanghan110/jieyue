package com.jieyue.ordercommission.order;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单行台账的导入模板、完整台账字段与 Excel 表头映射。
 * 编号由系统按列表顺序生成，不在导入模板表头中。
 */
public final class OrderLineLedgerColumns {

    public static final List<String> IMPORT_HEADERS = List.of(
            "下单日期", "开票日期", "采购组", "客户", "客户订购部门", "客户订购人", "客户采购",
            "PO编号1", "PO编号2", "PO编号3", "客户料号Code", "商品ID", "订单数量",
            "销售未税单价", "销售负责人", "现况", "成本未税单价", "供应商"
    );

    public static final List<String> TEMPLATE_HEADERS = List.of(
            "下单日期", "开票日期", "是否已完成开票", "开票金额", "开票数量", "采购组", "客户",
            "客户订购部门", "客户订购人", "客户采购", "PO编号1", "PO编号2", "PO编号3",
            "客户料号", "商品ID", "客户描述", "商品名称", "商品型号",
            "品牌", "订单数量", "单位", "销售未税单价", "销售未税总价", "销售含税单价", "销售含税总价",
            "销售负责人", "现况", "成本未税单价", "成本未税总价", "成本含税单价", "成本含税总价",
            "附件", "备注", "供应商", "供应商联系人", "供应商联系方式",
            "提成人员", "提成金额", "未税毛利润率", "未税毛利润", "含税毛利润"
    );

    private static final Map<String, String> OPTIONAL_IMPORT_FIELD_BY_HEADER = Map.of(
            "备注", "remarks"
    );

    private static final Map<String, String> CANONICAL_FIELD_BY_HEADER = buildCanonicalMap();

    private static final Map<String, List<String>> HEADER_ALIASES = Map.ofEntries(
            Map.entry("客户料号", List.of("客户料号", "客户料号Code", "客户料号 Code")),
            Map.entry("客户料号Code", List.of("客户料号Code", "客户料号", "客户料号 Code")),
            Map.entry("商品型号", List.of("商品型号", "型号")),
            Map.entry("订单数量", List.of("订单数量", "数量")),
            Map.entry("销售未税单价", List.of("销售未税单价", "销售价", "销售 未税单价")),
            Map.entry("销售未税总价", List.of("销售未税总价", "销售 未税总价")),
            Map.entry("销售含税单价", List.of("销售含税单价", "销售 含税单价")),
            Map.entry("销售含税总价", List.of("销售含税总价", "销售 含税总价")),
            Map.entry("成本未税单价", List.of("成本未税单价", "成本价", "成本 未税单价")),
            Map.entry("成本未税总价", List.of("成本未税总价", "成本 未税总价")),
            Map.entry("成本含税单价", List.of("成本含税单价", "成本 含税单价")),
            Map.entry("成本含税总价", List.of("成本含税总价", "成本 含税总价")),
            Map.entry("供应商联系人", List.of("供应商联系人", "供应商 联系人")),
            Map.entry("供应商联系方式", List.of("供应商联系方式", "供应商 联系方式")),
            Map.entry("未税毛利润率", List.of("未税毛利润率", "未税 毛利润率")),
            Map.entry("未税毛利润", List.of("未税毛利润", "未税 毛利润")),
            Map.entry("含税毛利润", List.of("含税毛利润", "含税 毛利润")),
            Map.entry("销售负责人", List.of("销售负责人", "销售", "担当"))
    );

    private OrderLineLedgerColumns() {
    }

    public static Map<String, String> buildFieldMapping(Map<String, Integer> headerIndex) {
        return buildFieldMapping(headerIndex, CANONICAL_FIELD_BY_HEADER);
    }

    public static Map<String, String> buildImportFieldMapping(Map<String, Integer> headerIndex) {
        Map<String, String> importFieldByHeader = new LinkedHashMap<>();
        for (String header : IMPORT_HEADERS) {
            importFieldByHeader.put(header, fieldName(header));
        }
        return buildFieldMapping(headerIndex, importFieldByHeader);
    }

    private static Map<String, String> buildFieldMapping(
            Map<String, Integer> headerIndex,
            Map<String, String> canonicalFieldByHeader
    ) {
        Map<String, String> mapping = new LinkedHashMap<>();
        mapHeaders(headerIndex, canonicalFieldByHeader, mapping);
        mapHeaders(headerIndex, OPTIONAL_IMPORT_FIELD_BY_HEADER, mapping);
        return mapping;
    }

    private static void mapHeaders(
            Map<String, Integer> headerIndex,
            Map<String, String> definitions,
            Map<String, String> mapping
    ) {
        for (Map.Entry<String, String> entry : definitions.entrySet()) {
            String canonicalHeader = entry.getKey();
            String field = entry.getValue();
            if (mapping.containsKey(field)) {
                continue;
            }
            for (String candidate : headerCandidates(canonicalHeader)) {
                String normalizedCandidate = OrderExcelParser.normalizeHeader(candidate);
                for (Map.Entry<String, Integer> header : headerIndex.entrySet()) {
                    if (OrderExcelParser.normalizeHeader(header.getKey()).equals(normalizedCandidate)) {
                        mapping.put(field, header.getKey());
                        break;
                    }
                }
                if (mapping.containsKey(field)) {
                    break;
                }
            }
        }
    }

    public static List<String> headerCandidates(String canonicalHeader) {
        return HEADER_ALIASES.getOrDefault(canonicalHeader, List.of(canonicalHeader));
    }

    public static String canonicalField(String header) {
        String field = CANONICAL_FIELD_BY_HEADER.get(header);
        if (field != null) {
            return field;
        }
        return OPTIONAL_IMPORT_FIELD_BY_HEADER.getOrDefault(header, header);
    }

    private static Map<String, String> buildCanonicalMap() {
        Map<String, String> map = new LinkedHashMap<>();
        for (String header : TEMPLATE_HEADERS) {
            map.put(header, fieldName(header));
        }
        return Map.copyOf(map);
    }

    private static String fieldName(String header) {
        return switch (header) {
            case "下单日期" -> "orderDate";
            case "开票日期" -> "invoiceDate";
            case "是否已完成开票" -> "invoiceCompletionStatus";
            case "开票金额" -> "invoicedSalesAmount";
            case "开票数量" -> "invoicedQuantity";
            case "提成金额" -> "commissionAmountText";
            case "采购组" -> "salesGroup";
            case "客户" -> "customer";
            case "客户订购部门" -> "customerOrderDept";
            case "客户订购人" -> "customerOrderContact";
            case "客户采购" -> "customerPurchaser";
            case "PO编号1" -> "poNo1";
            case "PO编号2" -> "poNo2";
            case "PO编号3" -> "poNo3";
            case "客户料号Code", "客户料号" -> "customerPartNo";
            case "商品ID" -> "productId";
            case "客户描述" -> "customerDescription";
            case "商品名称" -> "productName";
            case "商品型号" -> "model";
            case "品牌" -> "brand";
            case "订单数量" -> "quantity";
            case "单位" -> "unit";
            case "销售未税单价" -> "salesPrice";
            case "销售未税总价" -> "salesAmount";
            case "销售含税单价" -> "salesPriceInTax";
            case "销售含税总价" -> "salesAmountInTax";
            case "销售负责人" -> "assignee";
            case "现况" -> "status";
            case "成本未税单价" -> "costPrice";
            case "成本未税总价" -> "costAmount";
            case "成本含税单价" -> "costPriceInTax";
            case "成本含税总价" -> "costAmountInTax";
            case "附件" -> "attachmentNote";
            case "备注" -> "remarks";
            case "供应商" -> "supplier";
            case "供应商联系人" -> "supplierContact";
            case "供应商联系方式" -> "supplierContactInfo";
            case "提成人员" -> "commissionRates";
            case "未税毛利润率" -> "grossProfitRate";
            case "未税毛利润" -> "grossProfit";
            case "含税毛利润" -> "grossProfitInTax";
            default -> header;
        };
    }
}
